// The three money forms on the home page: Send, Request and Add money (FR-20 to FR-23, FR-30, UI-Spec 3.5).
// Client checks are UX only: the server checks everything again. Money stays a STRING from the form to the
// server and back (NFR-10); the browser never adds, compares or rounds it. Server text goes in with textContent.
import { api, ApiError } from './api.js';
import { byId, clear, el } from './dom.js';
import { formatMoney } from './format.js';
import { messageFor } from './errors.js';
import { createIntent } from './intent-key.js';
import { onFrozenChange, moneyMoved, requestsChanged } from './account-state.js';
import { pageAllowed } from './nav.js';

const AMOUNT_FORMAT = /^\d{1,7}(\.\d{1,2})?$/;
const HANDLE_FORMAT = /^[A-Za-z0-9_]{3,20}$/;
const NETWORK_KEYED = "We couldn't confirm your payment. It may or may not have gone through. Trying again is safe: it can't charge you twice.";
const NETWORK_REQUEST = 'Check your requests list before trying again.';

// field name sent to the server -> id of the input on the page
const FORMS = {
    send: { fields: { recipientHandle: 'send-to', amount: 'send-amount', memo: 'send-memo' }, idle: 'Send money', busy: 'Sending...' },
    request: { fields: { payerHandle: 'request-from', amount: 'request-amount', memo: 'request-memo' }, idle: 'Request money', busy: 'Requesting...' },
    topup: { fields: { amount: 'topup-amount' }, idle: 'Add money', busy: 'Adding...' },
};
const inFlight = { send: false, request: false, topup: false };
const intents = { send: createIntent(), topup: createIntent() }; // creating a request has no idempotency key (Architecture 4.3)

// ---------- small helpers shared by the three forms ----------

function readValues(prefix) {
    const values = {};
    for (const [name, id] of Object.entries(FORMS[prefix].fields)) {
        const text = byId(id).value;
        values[name] = name === 'memo' || name === 'amount' ? text : text.trim().replace(/^@/, '');
    }
    if (values.memo === '') delete values.memo; // an empty memo is simply no memo
    return values;
}

/** Quick format checks for fast feedback. Returns field name -> message (empty when fine). No money arithmetic. */
export function checkValues(values) {
    const problems = {};
    for (const name of ['recipientHandle', 'payerHandle']) {
        if (name in values && !HANDLE_FORMAT.test(values[name])) problems[name] = 'Use 3 to 20 letters, numbers, or underscores.';
    }
    if (!AMOUNT_FORMAT.test(values.amount ?? '') || !/[1-9]/.test(values.amount)) problems.amount = 'Enter dollars and cents, like 25.00.';
    return problems;
}

function setBusy(prefix, busy) {
    const button = byId(prefix + '-submit');
    button.disabled = busy;
    button.classList.toggle('is-loading', busy);
    button.setAttribute('aria-busy', String(busy));
    button.textContent = busy ? FORMS[prefix].busy : FORMS[prefix].idle;
    for (const id of Object.values(FORMS[prefix].fields)) byId(id).readOnly = busy; // readonly keeps the value readable
    if (busy) byId('status').textContent = prefix === 'send' ? 'Sending your payment...' : 'Working...';
}

function clearErrors(prefix) {
    clear(byId(prefix + '-notice'));
    for (const id of Object.values(FORMS[prefix].fields)) {
        const box = byId(id + '-error');
        clear(box);
        box.hidden = true;
        byId(id).removeAttribute('aria-invalid');
        byId(id).classList.remove('is-invalid');
    }
}

function showFieldError(prefix, name, message) {
    const id = FORMS[prefix].fields[name];
    if (!id) return;
    const box = byId(id + '-error');
    clear(box);
    box.append(el('span', { text: 'Error: ' + message }));
    box.hidden = false;
    byId(id).setAttribute('aria-invalid', 'true');
    byId(id).classList.add('is-invalid');
}

function showNotice(prefix, message) {
    const notice = el('p', { className: 'notice notice-error', text: 'Error: ' + message, attrs: { tabindex: '-1' } });
    clear(byId(prefix + '-notice'));
    byId(prefix + '-notice').append(notice);
    byId('status').textContent = message;
    notice.focus(); // the busy button lost focus, so move it to the message
}

function showSuccess(prefix, sentence) {
    byId(prefix + '-form').hidden = true;
    byId(prefix + '-success-text').textContent = 'Success: ' + sentence;
    byId(prefix + '-success').hidden = false;
    byId(prefix + '-success-title').focus();
    byId('status').textContent = 'Success: ' + sentence;
}

/** Turn a failed call into messages on the page. The key is kept so a retry is a safe replay (UI-Spec 3.5). */
function showFailure(prefix, error) {
    if (!(error instanceof ApiError)) throw error;
    clearErrors(prefix);
    if (error.status === 0) {
        showNotice(prefix, prefix === 'request' ? NETWORK_REQUEST : NETWORK_KEYED);
    } else if (error.code === 'VALIDATION_FAILED') {
        for (const [name, message] of Object.entries(error.errors)) showFieldError(prefix, name, message);
        showNotice(prefix, 'Please fix the highlighted fields.');
    } else if (error.code === 'NOT_FOUND' && prefix !== 'topup') {
        showFieldError(prefix, prefix === 'send' ? 'recipientHandle' : 'payerHandle', "We couldn't find that handle.");
        showNotice(prefix, "We couldn't find that handle.");
    } else {
        if (error.code === 'IDEMPOTENCY_KEY_REUSED') intents[prefix].reset(); // start a new payment with a new key
        showNotice(prefix, messageFor(error, prefix));
    }
}

/** The shared submit path for Add money and Request money. Send is written out in full below. */
async function submitSimple(prefix, path, values, intent) {
    if (inFlight[prefix]) return;
    inFlight[prefix] = true;
    setBusy(prefix, true);
    try {
        await api.post(path, values, intent ? { idempotencyKey: intent.keyFor(values) } : undefined);
        const amount = formatMoney(values.amount);
        showSuccess(prefix, prefix === 'topup'
            ? 'Added ' + amount + ' from Demo Bank (simulated).'
            : 'You asked @' + values.payerHandle + ' for ' + amount + '.');
        if (prefix === 'topup') moneyMoved();
        else requestsChanged(); // the new request belongs in the outgoing list
    } catch (error) {
        showFailure(prefix, error);
    } finally {
        inFlight[prefix] = false;
        if (byId(prefix + '-success').hidden) setBusy(prefix, false);
    }
}

async function onSubmit(prefix, event) {
    event.preventDefault();
    if (inFlight[prefix] || byId(prefix + '-submit').disabled) return; // a second click or Enter does nothing
    clearErrors(prefix);
    const values = readValues(prefix);
    const problems = checkValues(values);
    if (Object.keys(problems).length > 0) {
        for (const [name, message] of Object.entries(problems)) showFieldError(prefix, name, message);
        const first = Object.keys(problems)[0];
        byId(FORMS[prefix].fields[first]).focus();
        return;
    }
    if (prefix === 'send') return sendMoney(values);
    return submitSimple(prefix, prefix === 'topup' ? '/api/topups' : '/api/requests', values, prefix === 'topup' ? intents.topup : null);
}

/** Send. Disable at once, one key per intent, success clears the key, a failure keeps it (T33). */
async function sendMoney(values) {
    inFlight.send = true; // set in the same event tick as the click: a double-click cannot slip a second request in
    setBusy('send', true);
    try {
        // The key is created on the first press and kept for retries of the SAME payment (new values: new key).
        await api.post('/api/transfers', values, { idempotencyKey: intents.send.keyFor(values) });
        showSuccess('send', 'You sent ' + formatMoney(values.amount) + ' to @' + values.recipientHandle + '.');
        moneyMoved(); // balance and feed are re-read from the server, never calculated here
    } catch (error) {
        showFailure('send', error);
    } finally {
        inFlight.send = false;
        if (byId('send-success').hidden) setBusy('send', false);
    }
}

// ---------- frozen accounts (UI-Spec 3.4): the server is the real control, this is only the explanation ----------

function applyFrozen(frozen) {
    for (const prefix of Object.keys(FORMS)) {
        byId(prefix + '-frozen').hidden = !frozen;
        byId(prefix + '-submit').disabled = frozen;
        for (const id of Object.values(FORMS[prefix].fields)) byId(id).disabled = frozen;
    }
}

// ---------- wiring ----------

function wire() {
    for (const prefix of Object.keys(FORMS)) {
        byId(prefix + '-form').addEventListener('submit', (event) => onSubmit(prefix, event));
        byId(prefix + '-another').addEventListener('click', () => {
            if (intents[prefix]) intents[prefix].reset(); // a new intent starts with a new key
            byId(prefix + '-form').reset();
            clearErrors(prefix);
            byId(prefix + '-success').hidden = true;
            byId(prefix + '-form').hidden = false;
            setBusy(prefix, false);
            byId(Object.values(FORMS[prefix].fields)[0]).focus();
        });
    }
    for (const [prefix, memoId] of [['send', 'send-memo'], ['request', 'request-memo']]) {
        byId(memoId).addEventListener('input', () => {
            byId(memoId + '-count').textContent = byId(memoId).value.length + ' of 280 characters';
        });
    }
    onFrozenChange(applyFrozen);
}

if (pageAllowed) wire();
