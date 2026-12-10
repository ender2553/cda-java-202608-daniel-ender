// Where the token lives on the client: sessionStorage (Architecture 1.3). It survives page loads inside
// one tab and disappears when the tab closes. Any script on this origin can read it (T26). CSP arrives on
// Day 3; today the protection is textContent-only rendering and the 15-minute expiry.

const TOKEN_KEY = 'peerpay.token';

export function saveToken(token) {
    sessionStorage.setItem(TOKEN_KEY, token);
}

export function getToken() {
    return sessionStorage.getItem(TOKEN_KEY);
}

export function clearToken() {
    sessionStorage.removeItem(TOKEN_KEY);
}

/** Signing out is just forgetting the token: there is no server session to end. */
export function logout() {
    clearToken();
}

/**
 * Reads the handle and role OUT OF the token, for DISPLAY ONLY: the nav bar's "@handle" and whether to
 * show the Admin link. The browser cannot verify the signature, so nothing here is a security decision.
 * The server decides on every request (FR-19, T25). Returns null when there is no readable token.
 */
export function displayInfo() {
    const token = getToken();
    if (!token) return null;
    try {
        const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
        const bytes = Uint8Array.from(atob(payload), (c) => c.charCodeAt(0));
        const claims = JSON.parse(new TextDecoder().decode(bytes));
        const roles = Array.isArray(claims.roles) ? claims.roles : [];
        return { handle: String(claims.handle ?? ''), role: roles.includes('ADMIN') ? 'ADMIN' : 'USER' };
    } catch {
        return null;
    }
}
