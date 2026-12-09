// Tiny DOM helpers. Rule for the whole project: text from anywhere (user, server, URL)
// goes in with textContent, never as markup. No HTML-string insertion anywhere (NFR-06, T13).

/**
 * Build an element: el('p', { text, className, attrs }, [children]).
 * Attribute names and values must be trusted constants written in our own code, never user or server data.
 */
export function el(tag, { text, className, attrs } = {}, children = []) {
    // TODO D1-L13: el helper
    throw new Error('TODO D1-L13');
}

/** Remove every child of a node. */
export function clear(node) {
    node.replaceChildren();
}

/** Find an element by id; fail loudly if the page and script disagree. */
export function byId(id) {
    const node = document.getElementById(id);
    if (!node) throw new Error('Missing element #' + id);
    return node;
}
