// Display formatting. Money arrives as a JSON STRING ("12.50") and goes straight into Intl: never
// Number(), parseFloat or a unary plus, because JavaScript numbers are doubles (NFR-10, T32).
// Day 3 adds times, signed amounts and the audit labels.

const dollars = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });
const mediumDate = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' });

/** "12.50" becomes "$12.50". Modern engines read the decimal string exactly. */
export function formatMoney(amountString) {
    return dollars.format(amountString);
}

/** An ISO-8601 timestamp from the server, as a local date such as "Dec 8, 2026". */
export function formatDate(iso) {
    return mediumDate.format(new Date(iso));
}

const signedDollars = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD', signDisplay: 'exceptZero' });
const shortDateTime = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' });
const longDateTime = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'medium' });

/**
 * "+$25.00" or "-$25.00". The sign is put on the STRING ("-" + "25.00"): no Number(), no arithmetic on money (NFR-10).
 * direction is "IN" or "OUT" as the server sent it.
 */
export function formatSignedMoney(amountString, direction) {
    return signedDollars.format(direction === 'OUT' ? '-' + amountString : amountString);
}

/** Browser locale and local time zone, for example "Dec 8, 2026, 4:02 PM". */
export function formatTime(iso) {
    return shortDateTime.format(new Date(iso));
}

/** Same with seconds, for the audit log. */
export function formatTimeWithSeconds(iso) {
    return longDateTime.format(new Date(iso));
}

/** A fixed lookup of readable audit action names (the server sends the enum name). */
export const ACTION_LABELS = {
    REGISTER: 'Register',
    LOGIN_SUCCESS: 'Login success',
    LOGIN_FAILURE: 'Login failure',
    LOCKOUT: 'Lockout',
    TOPUP: 'Top-up',
    TRANSFER: 'Transfer',
    REQUEST_CREATED: 'Request created',
    REQUEST_ACCEPTED: 'Request accepted',
    REQUEST_DECLINED: 'Request declined',
    REQUEST_CANCELLED: 'Request cancelled',
    FREEZE: 'Freeze',
    UNFREEZE: 'Unfreeze',
};

export function actionLabel(action) {
    return Object.hasOwn(ACTION_LABELS, action) ? ACTION_LABELS[action] : 'Unknown';
}

/** "user 7" or "transfer 42"; "-" when the event has no target. The type comes from the database. */
export function targetLabel(targetType, targetId) {
    if (targetType === null || targetType === undefined || targetId === null || targetId === undefined) return '-';
    return String(targetType).toLowerCase() + ' ' + targetId;
}
