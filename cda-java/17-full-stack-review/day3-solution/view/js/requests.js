// Home page, Requests card (FR-24, FR-25): incoming and outgoing money requests. Accept pays through the server
// with its own idempotency key per row; Decline and Cancel have no key (the server's state guard makes a repeat
// harmless). Frozen users cannot accept (UI-Spec 3.4); the server enforces it either way. Text via textContent only.
import { api, ApiError } from './api.js';
import { el, clear, byId } from './dom.js';
import { formatMoney, formatTime } from './format.js';
import { messageFor } from './errors.js';
import { createIntent } from './intent-key.js';
import { onFrozenChange, onMoneyMoved, onRequestsChanged, moneyMoved } from './account-state.js';
import { pageAllowed } from './nav.js';

const state = { page: 0, box: 'all', frozen: false };
const acceptIntents = new Map(); // request id -> its idempotency intent, kept until success
const busyRows = new Set(); // request ids with an action in flight
let latestRequest = 0;

const STATUS_BADGES = {
    PENDING: ['badge badge-accent', 'Pending'],
    ACCEPTED: ['badge badge-success', 'Accepted'],
    DECLINED: ['badge badge-danger', 'Declined'],
    CANCELLED: ['badge badge-neutral', 'Cancelled'],
};

/** Fixed sentence plus the amount; the handle is user data and goes in as its own text node via el(). */
function describe(request) {
    const amount = formatMoney(request.amount);
    return request.direction === 'INCOMING'
        ? el('span', { className: 'user-text' }, [el('strong', { text: '@' + request.counterpartyHandle }), el('span', { text: ' requests ' + amount + ' from you' })])
        : el('span', { className: 'user-text' }, [el('span', { text: 'You requested ' + amount + ' from ' }), el('strong', { text: '@' + request.counterpartyHandle })]);
}

function actionButton(label, className, onClick) {
    const button = el('button', { className: 'btn btn-sm ' + className, text: label, attrs: { type: 'button' } });
    button.addEventListener('click', () => onClick(button));
    return button;
}

/** One request row. Buttons: Accept and Decline (incoming, pending), Cancel (outgoing, pending). */
export function requestRow(request) {
    const [badgeClass, badgeText] = Object.hasOwn(STATUS_BADGES, request.status) ? STATUS_BADGES[request.status] : STATUS_BADGES.CANCELLED;
    const time = el('time', { text: formatTime(request.createdAt) });
    time.dateTime = request.createdAt;
    const parts = [
        describe(request),
        el('div', { className: 'cluster' }, [time, el('span', { className: badgeClass, text: badgeText })]),
    ];
    if (request.memo) parts.push(el('p', { className: 'user-text user-text--clamp', text: request.memo }));
    const notice = el('div', { attrs: { role: 'alert' } });
    const buttons = [];
    if (request.status === 'PENDING') {
        if (request.direction === 'INCOMING') {
            const accept = actionButton('Accept', 'btn-primary', (button) => act(request, 'accept', buttons, notice, button));
            accept.disabled = state.frozen;
            buttons.push(accept, actionButton('Decline', 'btn-secondary', (button) => act(request, 'decline', buttons, notice, button)));
        } else {
            buttons.push(actionButton('Cancel', 'btn-secondary', (button) => act(request, 'cancel', buttons, notice, button)));
        }
    }
    if (buttons.length > 0) parts.push(el('div', { className: 'cluster' }, buttons));
    parts.push(notice);
    return el('li', { className: 'list-row stack' }, parts);
}

const WORKING = { accept: 'Accepting...', decline: 'Declining...', cancel: 'Cancelling...' };

async function act(request, action, buttons, notice, clicked) {
    if (busyRows.has(request.id)) return; // one action at a time per row
    busyRows.add(request.id);
    const before = buttons.map((button) => button.disabled);
    buttons.forEach((button) => { button.disabled = true; });
    const label = clicked.textContent;
    clicked.textContent = WORKING[action];
    clear(notice);
    try {
        if (action === 'accept') {
            if (!acceptIntents.has(request.id)) acceptIntents.set(request.id, createIntent());
            const key = acceptIntents.get(request.id).keyFor({ id: String(request.id) });
            await api.post('/api/requests/' + encodeURIComponent(request.id) + '/accept', undefined, { idempotencyKey: key });
            acceptIntents.delete(request.id);
            byId('status').textContent = 'Paid ' + formatMoney(request.amount) + ' to @' + request.counterpartyHandle + '.';
            moneyMoved(); // balance and activity reload; the list reloads below
        } else {
            await api.post('/api/requests/' + encodeURIComponent(request.id) + '/' + action);
            byId('status').textContent = 'Request ' + (action === 'decline' ? 'declined' : 'cancelled') + '.';
        }
        await load();
    } catch (error) {
        if (!(error instanceof ApiError)) throw error;
        clicked.textContent = label;
        buttons.forEach((button, index) => { button.disabled = before[index]; });
        notice.append(el('p', { className: 'notice notice-error', text: 'Error: ' + messageFor(error, 'action') }));
        byId('status').textContent = messageFor(error, 'action');
        if (error.code === 'NOT_FOUND' || error.code === 'REQUEST_NOT_PENDING') await load(); // the list changed under us
    } finally {
        busyRows.delete(request.id);
    }
}

async function load() {
    const ticket = ++latestRequest;
    clear(byId('requests-error'));
    byId('requests-empty').hidden = true;
    byId('requests-loading').hidden = false;
    byId('requests-card').setAttribute('aria-busy', 'true');
    byId('requests-prev').disabled = true;
    byId('requests-next').disabled = true;
    try {
        const data = await api.get('/api/requests?box=' + encodeURIComponent(state.box) + '&page=' + state.page);
        if (ticket !== latestRequest) return;
        const list = byId('requests-list');
        clear(list);
        list.append(...data.items.map(requestRow));
        byId('requests-empty').hidden = data.items.length > 0;
        byId('requests-page').textContent = 'Page ' + (data.page + 1);
        byId('requests-prev').disabled = data.page === 0;
        byId('requests-next').disabled = !data.hasNext;
    } catch (error) {
        if (ticket !== latestRequest) return;
        if (!(error instanceof ApiError)) throw error;
        const retry = el('button', { className: 'btn btn-secondary btn-sm', text: 'Try again', attrs: { type: 'button' } });
        retry.addEventListener('click', load);
        byId('requests-error').append(el('p', { className: 'notice notice-error', text: 'Error: ' + messageFor(error), attrs: { role: 'alert' } }), retry);
    } finally {
        if (ticket === latestRequest) {
            byId('requests-loading').hidden = true;
            byId('requests-card').setAttribute('aria-busy', 'false');
        }
    }
}

if (pageAllowed) {
    byId('requests-box').addEventListener('change', () => {
        state.box = byId('requests-box').value;
        state.page = 0;
        load();
    });
    byId('requests-prev').addEventListener('click', () => {
        if (state.page > 0) state.page -= 1;
        load();
    });
    byId('requests-next').addEventListener('click', () => {
        state.page += 1;
        load();
    });
    onFrozenChange((frozen) => {
        state.frozen = frozen;
        byId('requests-frozen').hidden = !frozen;
        load(); // rows are rebuilt, so Accept picks up the new state
    });
    onRequestsChanged(load);
    onMoneyMoved(() => { /* accept reloads the list itself; a send or top-up changes no request */ });
}
