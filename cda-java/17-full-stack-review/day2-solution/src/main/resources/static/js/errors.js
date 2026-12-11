// Client-owned wording for failed calls (UI-Spec 4.0), so every page says the same thing.
// The text is shown with textContent by the caller; nothing here builds markup.
import { ApiError } from './api.js';

/** One sentence for an ApiError. Server `detail` text is used only for statuses that have no fixed wording. */
export function messageFor(error) {
    if (!(error instanceof ApiError)) throw error;
    if (error.status === 0) return error.detail; // network failure sentence set by api.js
    if (error.status === 403) return "You don't have permission to do that.";
    if (error.status === 501) return "This feature isn't built yet.";
    if (error.status === 429 || error.status >= 500) {
        // The correlation id is plain text so it can be matched to the server log.
        return 'Something went wrong on our side. Please try again. Reference: ' + (error.correlationId ?? 'none');
    }
    return error.detail;
}
