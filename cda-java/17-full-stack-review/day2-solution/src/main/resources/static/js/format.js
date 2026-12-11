// Display formatting. Money arrives as a JSON STRING ("12.50") and goes straight into Intl: never
// Number(), parseFloat or a unary plus, because JavaScript numbers are doubles (NFR-10, T32).
// Day 3 adds formatTime for the activity feed.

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
