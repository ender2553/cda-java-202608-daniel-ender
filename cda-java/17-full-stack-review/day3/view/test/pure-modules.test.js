// Run: node --test   (from the view folder)   (Node 22 or later, no packages)
// Pure helpers added on Day 3: intent-key.js, account-state.js, the new format.js and errors.js parts, the api.js key header.
import test from 'node:test';
import assert from 'node:assert/strict';
import { createIntent } from '../js/intent-key.js';
import * as hub from '../js/account-state.js';
import { formatSignedMoney, formatTime, formatTimeWithSeconds, actionLabel, targetLabel, ACTION_LABELS } from '../js/format.js';
import { ApiError, api } from '../js/api.js';
import { messageFor } from '../js/errors.js';

// ---------- intent-key.js ----------

test('one key per intent: the same values keep the key, changed values get a new one', () => {
    let n = 0;
    const intent = createIntent(() => 'key-' + ++n);
    const values = { recipientHandle: 'bob', amount: '25.00' };
    assert.equal(intent.keyFor(values), 'key-1');
    assert.equal(intent.keyFor({ ...values }), 'key-1'); // a retry of the same payment
    assert.equal(intent.keyFor({ ...values, amount: '26.00' }), 'key-2'); // edited: a new intent
    assert.equal(intent.keyFor({ ...values, amount: '26.00' }), 'key-2');
});

test('reset forgets the key, so the next press starts a new intent', () => {
    let n = 0;
    const intent = createIntent(() => 'k' + ++n);
    assert.equal(intent.keyFor({ a: '1' }), 'k1');
    intent.reset();
    assert.equal(intent.keyFor({ a: '1' }), 'k2');
});

test('the default key generator makes a UUID', () => {
    assert.match(createIntent().keyFor({}), /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/);
});

// ---------- account-state.js ----------

test('frozen listeners get the current value at once and every change', () => {
    const seen = [];
    hub.onFrozenChange((value) => seen.push(value));
    hub.setFrozen(true);
    hub.setFrozen(0);
    assert.deepEqual(seen, [false, true, false]);
    assert.equal(hub.isFrozen(), false);
});

test('money-moved and requests-changed notify their listeners', () => {
    let moved = 0;
    let changed = 0;
    hub.onMoneyMoved(() => { moved += 1; });
    hub.onRequestsChanged(() => { changed += 1; });
    hub.moneyMoved();
    hub.requestsChanged();
    hub.requestsChanged();
    assert.deepEqual([moved, changed], [1, 2]);
});

// ---------- format.js (Day 3 parts) ----------

test('signed money puts the sign on the string and never uses Number()', () => {
    assert.equal(formatSignedMoney('25.00', 'OUT'), '-$25.00');
    assert.equal(formatSignedMoney('25.00', 'IN'), '+$25.00');
    assert.equal(formatSignedMoney('9007199254740993.01', 'IN'), '+$9,007,199,254,740,993.01'); // a double would round this
});

test('times are readable and the audit time has seconds', () => {
    const short = formatTime('2026-12-08T16:02:11Z');
    const long = formatTimeWithSeconds('2026-12-08T16:02:11Z');
    assert.match(short, /2026/);
    assert.notEqual(short, long);
    assert.match(long, /\d:\d\d:\d\d/);
});

test('audit labels come from a fixed map and unknown actions are not echoed', () => {
    assert.equal(Object.keys(ACTION_LABELS).length, 12);
    assert.equal(actionLabel('LOGIN_FAILURE'), 'Login failure');
    assert.equal(actionLabel('<img src=x>'), 'Unknown');
    assert.equal(actionLabel('constructor'), 'Unknown');
    assert.equal(targetLabel('USER', 7), 'user 7');
    assert.equal(targetLabel('TRANSFER', 42), 'transfer 42');
    assert.equal(targetLabel(null, null), '-');
    assert.equal(targetLabel(undefined, 3), '-');
});

// ---------- errors.js (Day 3 parts) ----------

const err = (status, code, extra = {}) => new ApiError({ status, code, detail: 'server words', ...extra });

test('money codes have client-owned wording, and the frozen code beats the generic 403', () => {
    assert.equal(messageFor(err(403, 'ACCOUNT_FROZEN')), "Your account is frozen. You can't move money.");
    assert.equal(messageFor(err(403, 'FORBIDDEN')), "You don't have permission to do that.");
    assert.equal(messageFor(err(422, 'INSUFFICIENT_FUNDS')), "You don't have enough balance for this payment.");
    assert.equal(messageFor(err(422, 'RECIPIENT_FROZEN')), "That account can't receive money right now.");
    assert.match(messageFor(err(422, 'TOPUP_LIMIT_EXCEEDED')), /\$2,000\.00 in 24 hours/);
    assert.match(messageFor(err(409, 'IDEMPOTENCY_KEY_REUSED')), /already submitted with different details/);
    assert.equal(messageFor(err(409, 'REQUEST_NOT_PENDING')), 'This request was already answered or cancelled.');
    assert.equal(messageFor(err(422, 'TARGET_NOT_FREEZABLE')), "That account can't be frozen.");
});

test('context changes the wording of self-transfer and of a missing request', () => {
    assert.equal(messageFor(err(422, 'SELF_TRANSFER')), "You can't send money to yourself.");
    assert.equal(messageFor(err(422, 'SELF_TRANSFER'), 'request'), "You can't request money from yourself.");
    assert.equal(messageFor(err(404, 'NOT_FOUND'), 'action'), "That request isn't available.");
    assert.equal(messageFor(err(404, 'NOT_FOUND')), 'server words');
});

// ---------- api.js: the Idempotency-Key header ----------

test('idempotencyKey becomes the Idempotency-Key header, and without it no header is sent', async () => {
    const calls = [];
    globalThis.sessionStorage = { getItem: () => null, setItem() {}, removeItem() {} };
    globalThis.window = { location: { assign() {} } };
    globalThis.fetch = async (path, options) => {
        calls.push({ path, options });
        return { ok: true, status: 201, json: async () => ({ id: 1 }) };
    };

    await api.post('/api/transfers', { amount: '1.00' }, { idempotencyKey: 'abc-123' });
    await api.post('/api/requests/9/decline');

    assert.equal(calls[0].options.headers['Idempotency-Key'], 'abc-123');
    assert.equal(calls[0].options.body, '{"amount":"1.00"}');
    assert.equal('Idempotency-Key' in calls[1].options.headers, false);
    assert.equal(calls[1].options.body, undefined);
});
