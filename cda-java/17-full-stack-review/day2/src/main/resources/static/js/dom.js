// Tiny DOM helpers. Rule for the whole project: text from anywhere (user, server, URL)
// goes in with textContent, never as markup. No HTML-string insertion anywhere (NFR-06, T13).

/**
 * Build an element: el('p', { text, className, attrs }, [children]).
 * Attribute names and values must be trusted constants written in our own code, never user or server data.
 */
export function el(tag, { text, className, attrs } = {}, children = []) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined) node.textContent = text; // text, never markup: data cannot become HTML
    for (const [name, value] of Object.entries(attrs ?? {})) {
        // Handlers and styles would bypass the CSP rule: no on* and no style, ever.
        if (/^(on|style)/i.test(name)) throw new Error('Attribute not allowed: ' + name);
        // Links and sources stay on our own site: "/path" or "#anchor" only ("//host" and "/\host" leave it).
        if (/^(href|src)$/i.test(name) && !/^(#|\/(?![\/\\]))/.test(String(value))) {
            throw new Error('Link target not allowed: ' + name);
        }
        node.setAttribute(name, value);
    }
    node.append(...children);
    return node;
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
