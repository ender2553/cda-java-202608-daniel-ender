// Shared test helper (not a test): a tiny fake browser, just enough for the page modules.
// getElementById creates a node on demand, so a page module can be imported without the real HTML.
// Run the tests with: node --test   (from the view folder)   (Node 22 or later, no packages)

export class FakeNode {
    constructor(tag) {
        this.tag = tag;
        this.attributes = {};
        this.children = [];
        this.listeners = {};
        this.textContent = '';
        this.className = '';
        this.dataset = {};
        this.hidden = false;
        this.disabled = false;
        this.readOnly = false;
        this.value = '';
        this.classList = {
            toggle: (name, force) => {
                const names = new Set(this.className.split(' ').filter(Boolean));
                const on = force === undefined ? !names.has(name) : force;
                if (on) names.add(name); else names.delete(name);
                this.className = [...names].join(' ');
                return on;
            },
            add: (name) => this.classList.toggle(name, true),
            remove: (name) => this.classList.toggle(name, false),
            contains: (name) => this.className.split(' ').includes(name),
        };
    }
    setAttribute(name, value) { this.attributes[name] = String(value); }
    getAttribute(name) { return Object.hasOwn(this.attributes, name) ? this.attributes[name] : null; }
    removeAttribute(name) { delete this.attributes[name]; }
    append(...nodes) { this.children.push(...nodes); }
    replaceChildren() { this.children = []; }
    addEventListener(type, fn) { (this.listeners[type] ??= []).push(fn); }
    focus() { globalThis.document.activeElement = this; }
    reset() { this.wasReset = true; }
    /** Fires every listener for the event type (sync); returns the promises the handlers returned. */
    fire(type, event = {}) {
        return (this.listeners[type] ?? []).map((fn) => fn({ preventDefault() {}, currentTarget: this, target: this, ...event }));
    }
    click() { return Promise.all(this.fire('click')); }
}

/** All text under a node, own text first. */
export function textOf(node) {
    return node.textContent + node.children.map(textOf).join('');
}

export function findAll(node, predicate, found = []) {
    if (predicate(node)) found.push(node);
    for (const child of node.children) findAll(child, predicate, found);
    return found;
}

export const buttonsOf = (node) => findAll(node, (n) => n.tag === 'button');

export const part = (value) => Buffer.from(JSON.stringify(value)).toString('base64url');
export const tokenFor = (roles, handle = 'pat') => part({ alg: 'HS256' }) + '.' + part({ handle, roles }) + '.sig';

/** A fetch answer like the real one: ok, status and an async json(). */
export function reply(status, body, headers = {}) {
    return {
        ok: status >= 200 && status < 300,
        status,
        headers: { get: (name) => headers[name] ?? null },
        json: async () => {
            if (body === undefined) throw new SyntaxError('no body');
            return body;
        },
    };
}

/**
 * Installs the fake browser. `respond(path, options)` answers every fetch. Returns the nodes by id, the recorded
 * calls and the redirects. Import the page module AFTER calling this.
 */
export function installBrowser({ roles = ['USER'], path = '/app.html', respond = () => reply(200, {}) } = {}) {
    const nodes = new Map();
    const calls = [];
    const replaced = [];
    const data = new Map([['peerpay.token', tokenFor(roles)]]);
    globalThis.sessionStorage = {
        getItem: (key) => (data.has(key) ? data.get(key) : null),
        setItem: (key, value) => data.set(key, String(value)),
        removeItem: (key) => data.delete(key),
    };
    globalThis.window = { location: { pathname: path, replace: (url) => replaced.push(url), assign: (url) => replaced.push(url) } };
    globalThis.document = {
        activeElement: null,
        createElement: (tag) => new FakeNode(tag),
        getElementById: (id) => {
            if (!nodes.has(id)) nodes.set(id, new FakeNode('div'));
            return nodes.get(id);
        },
    };
    globalThis.fetch = async (url, options) => {
        calls.push({ path: url, options });
        return respond(url, options);
    };
    return { nodes, calls, replaced, node: (id) => globalThis.document.getElementById(id) };
}

/** Lets pending promises (fetch, awaits) settle. */
export const settle = async () => {
    for (let i = 0; i < 10; i++) await new Promise((resolve) => setTimeout(resolve, 0));
};

let loads = 0;
/** Imports a module fresh (the query string defeats the module cache) so each test starts clean. */
export const freshImport = (relativePath) => import('../js/' + relativePath + '?load=' + ++loads);
