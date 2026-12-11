// Client-owned wording for failed calls (UI-Spec 4.0), so every page says the same thing.
// The text is shown with textContent by the caller; nothing here builds markup.
import { ApiError } from './api.js';

// Wording for the money codes (UI-Spec 4.0). The server sends only the code; the words are ours.
const CODE_MESSAGES = {
    ACCOUNT_FROZEN: "Your account is frozen. You can't move money.",
    SELF_TRANSFER: "You can't send money to yourself.",
    INSUFFICIENT_FUNDS: "You don't have enough balance for this payment.",
    RECIPIENT_FROZEN: "That account can't receive money right now.",
    TOPUP_LIMIT_EXCEEDED: 'That would go over the daily limit for adding money ($2,000.00 in 24 hours).',
    IDEMPOTENCY_KEY_REUSED: 'This payment was already submitted with different details. Please check your feed, then start a new payment.',
    REQUEST_NOT_PENDING: 'This request was already answered or cancelled.',
    TARGET_NOT_FREEZABLE: "That account can't be frozen.",
};

/**
 * One sentence for an ApiError. Server `detail` text is used only for statuses that have no fixed wording.
 * context "request" words the self-transfer message for a money REQUEST; "action" words a 404 for a request action.
 */
export function messageFor(error, context = '') {
    if (!(error instanceof ApiError)) throw error;
    if (error.status === 0) return error.detail; // network failure sentence set by api.js
    if (error.code === 'SELF_TRANSFER' && context === 'request') return "You can't request money from yourself.";
    if (error.code === 'NOT_FOUND' && context === 'action') return "That request isn't available.";
    if (Object.hasOwn(CODE_MESSAGES, error.code)) return CODE_MESSAGES[error.code]; // before the generic 403 below
    if (error.status === 403) return "You don't have permission to do that.";
    if (error.status === 501) return "This feature isn't built yet.";
    if (error.status === 429 || error.status >= 500) {
        // The correlation id is plain text so it can be matched to the server log.
        return 'Something went wrong on our side. Please try again. Reference: ' + (error.correlationId ?? 'none');
    }
    return error.detail;
}
