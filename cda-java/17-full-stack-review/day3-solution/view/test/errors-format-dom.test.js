// Run: node --test   (from the view folder)   (see auth.test.js)
import test from 'node:test';
import assert from 'node:assert/strict';
import { ApiError } from '../js/api.js';
import { messageFor } from '../js/errors.js';
import { formatMoney, formatDate } from '../js/format.js';
import { el, clear, byId } from '../js/dom.js';

// ---------- errors.messageFor ----------

const err = (status, extra = {}) => new ApiError({ status, code: 'X', detail: 'server words', ...extra });

test('messageFor: network, 403, 501 and 5xx/429 use client-owned wording', () => {
    assert.equal(messageFor(err(0, { detail: "Can't reach PeerPay." })), "Can't reach PeerPay.");
    assert.equal(messageFor(err(403)), "You don't have permission to do that.");
    assert.equal(messageFor(err(501)), "This feature isn't built yet.");
    assert.match(messageFor(err(500, { correlationId: 'abc-123' })), /Reference: abc-123$/);
    assert.match(messageFor(err(429)), /Reference: none$/);
});

test('messageFor: other statuses show the server detail, and a non-ApiError is rethrown', () => {
    assert.equal(messageFor(err(400)), 'server words');
    const boom = new Error('bug');
    assert.throws(() => messageFor(boom), (thrown) => thrown === boom);
});

// ---------- format.js ----------

test('formatMoney formats a decimal STRING without arithmetic', () => {
    assert.equal(formatMoney('12.50'), '$12.50');
    assert.equal(formatMoney('0.00'), '$0.00');
    assert.equal(formatMoney('1234567.89'), '$1,234,567.89');
    assert.equal(formatMoney('9007199254740993.01'), '$9,007,199,254,740,993.01'); // a double would round this
});

test('formatDate turns an ISO timestamp into a readable local date', () => {
    const text = formatDate('2026-12-08T12:00:00Z');
    assert.match(text, /2026/);
    assert.notEqual(text, '2026-12-08T12:00:00Z');
});

// ---------- dom.js: a tiny fake document, enough for el(), clear() and byId() ----------

class FakeNode {
    constructor(tag) {
        this.tag = tag;
        this.attributes = {};
        this.children = [];
        this.textContent = '';
        this.className = '';
    }
    setAttribute(name, value) { this.attributes[name] = String(value); }
    append(...nodes) { this.children.push(...nodes); }
    replaceChildren() { this.children = []; }
}

test.beforeEach(() => {
    const byIdMap = { here: new FakeNode('div') };
    globalThis.document = {
        createElement: (tag) => new FakeNode(tag),
        getElementById: (id) => byIdMap[id] ?? null,
    };
});

test('el puts text in as text, never as markup', () => {
    const node = el('p', { text: '<img src=x onerror=alert(1)>', className: 'notice' });
    assert.equal(node.textContent, '<img src=x onerror=alert(1)>');
    assert.equal(node.className, 'notice');
    assert.equal('innerHTML' in node, false);
});

test('el appends children and sets allowed attributes', () => {
    const child = new FakeNode('span');
    const node = el('a', { attrs: { href: '/path', id: 'x' } }, [child]);
    assert.equal(node.attributes.href, '/path');
    assert.equal(node.attributes.id, 'x');
    assert.deepEqual(node.children, [child]);
    assert.equal(el('a', { attrs: { href: '#top' } }).attributes.href, '#top');
});

for (const name of ['onclick', 'onerror', 'ONLOAD', 'style']) {
    test(`el refuses the attribute ${name}`, () => {
        assert.throws(() => el('div', { attrs: { [name]: 'x' } }), /Attribute not allowed/);
    });
}

for (const target of ['https://evil.example', '//evil.example', '/\\evil.example', 'javascript:alert(1)', 'relative.html', '']) {
    test(`el refuses the link target "${target}"`, () => {
        assert.throws(() => el('a', { attrs: { href: target } }), /Link target not allowed/);
        assert.throws(() => el('img', { attrs: { src: target } }), /Link target not allowed/);
    });
}

test('clear removes children and byId fails loudly for a missing element', () => {
    const node = el('div', {}, [new FakeNode('p')]);
    clear(node);
    assert.deepEqual(node.children, []);
    assert.ok(byId('here'));
    assert.throws(() => byId('missing'), /Missing element #missing/);
});
