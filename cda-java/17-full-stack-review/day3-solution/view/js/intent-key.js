// One idempotency key per user INTENT (FR-22, T33, UI-Spec 3.5). The key is created when the user first presses
// the button for a form, and kept while that same payment is retried: a network error, or a rejection the user
// has not changed anything about, resends the SAME key, so the server can recognise a repeat and move money once.
// If any field value changed since the last attempt, it is a new intent and gets a new key (otherwise the server
// would answer 409, "same key, different request").

/** newKey is injectable so tests need no browser; the default is crypto.randomUUID() (a secure context on 127.0.0.1). */
export function createIntent(newKey = () => crypto.randomUUID()) {
    let key = null;
    let lastValues = null;
    return {
        /** The key for this submit. `values` is the form's field values (strings only). */
        keyFor(values) {
            const text = JSON.stringify(values);
            if (key === null || text !== lastValues) key = newKey();
            lastValues = text;
            return key;
        },
        /** Forget the key: after "Send another payment", or when the server says the key was reused. */
        reset() {
            key = null;
            lastValues = null;
        },
    };
}
