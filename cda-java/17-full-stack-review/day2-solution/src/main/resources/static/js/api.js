// The one place that calls the server. JSON in, JSON out, and every failure becomes an
// ApiError built from the server's problem JSON (Architecture 1.7), so pages never parse errors.
import { getToken, clearToken } from './auth.js';

export class ApiError extends Error {
    constructor({ status, code, detail, errors = {}, correlationId = null }) {
        super(detail);
        this.status = status;
        this.code = code;
        this.detail = detail;
        this.errors = errors; // field -> message, from a 400 only
        this.correlationId = correlationId;
    }
}

/**
 * fetch() plus the session rules. Walked through on Day 2: the bearer header and the 401 handling.
 * Register and login are open to everyone, so they never get a token (an old, expired token would make
 * the server answer 401 even on an open route) and a 401 there is not "the session ended".
 */
async function fetchWithSession(path, options) {
    const isPublic = path.startsWith('/api/auth/');
    const token = isPublic ? null : getToken();
    if (token) options.headers.Authorization = 'Bearer ' + token; // the token travels in a header, never a cookie (T19)
    const response = await fetch(path, options);
    if (response.status === 401 && !isPublic) {
        clearToken();
        // A fixed marker, not the server's words: the login page shows one fixed sentence for it (UI-Spec 4.0).
        window.location.assign('index.html?reason=session');
        // The browser is already leaving. A promise that never settles keeps every page from showing an error
        // notice (or "Try again") for a moment before the sign-in page appears.
        return new Promise(() => {});
    }
    return response;
}

async function send(method, path, body) {
    const headers = {};
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    let response;
    try {
        response = await fetchWithSession(path, {
            method,
            headers,
            body: body === undefined ? undefined : JSON.stringify(body),
        });
    } catch {
        // fetch only rejects when the network fails, never for an HTTP error status.
        throw new ApiError({ status: 0, code: 'NETWORK', detail: "Can't reach PeerPay. Check your connection and try again." });
    }
    if (response.ok) {
        return response.status === 204 ? null : readJson(response);
    }
    throw await toApiError(response);
}

/** The body as JSON, or null when it is empty or not JSON (for example a proxy page). Never throws. */
async function readJson(response) {
    try {
        return await response.json();
    } catch {
        return null;
    }
}

async function toApiError(response) {
    const body = await readJson(response);
    // Only trust a plain object; null, a string, or an array falls back to the status alone.
    const problem = body !== null && typeof body === 'object' && !Array.isArray(body) ? body : {};
    const errors = problem.errors !== null && typeof problem.errors === 'object' && !Array.isArray(problem.errors)
        ? problem.errors : {};
    return new ApiError({
        status: response.status,
        code: typeof problem.code === 'string' ? problem.code : 'UNKNOWN',
        detail: typeof problem.detail === 'string' ? problem.detail : 'Something went wrong. Please try again.',
        errors,
        correlationId: typeof problem.correlationId === 'string' ? problem.correlationId : null,
    });
}

export const api = {
    get: (path) => send('GET', path),
    post: (path, body) => send('POST', path, body),
};
