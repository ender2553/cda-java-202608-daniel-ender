// Admin page, Users card (Day 2 list and search, Day 3 freeze and unfreeze). The server decides who may call this: a USER who
// opens this page gets 403 from the API and sees the notice below, whatever the page hides (FR-19, T25).
// Server text (handles, names, emails) goes in with textContent, never as markup (T13).
import { api, ApiError } from './api.js';
import { el, clear, byId } from './dom.js';
import { formatDate } from './format.js';
import { messageFor } from './errors.js';
import { pageAllowed } from './nav.js';

const state = { q: '', page: 0 };
let latestRequest = 0;

// Looked up once: showForbidden() empties the card, and these references must survive that.
const card = byId('users-card');
const loadingRow = byId('users-loading');
const errorBox = byId('users-error');
const emptyRow = byId('users-empty');
const body = byId('users-body');
const table = byId('users-table');
const prev = byId('users-prev');
const next = byId('users-next');

/** One cell. The data-label text is a fixed literal from this file: the phone layout shows it before the value. */
function cell(label, ...content) {
    return el('td', { attrs: { 'data-label': label } }, content);
}

const working = new Set(); // user ids with a freeze or unfreeze in flight
let confirming = null; // id of the row asking "Freeze @handle?"

function actionCell(user) {
    if (user.role === 'ADMIN') return cell('Action', el('span', { className: 'hint', text: "Can't be frozen" }));
    if (working.has(user.id)) {
        return cell('Action', el('button', { className: 'btn btn-secondary btn-sm', text: user.frozen ? 'Unfreezing...' : 'Freezing...', attrs: { type: 'button', disabled: '' } }));
    }
    if (!user.frozen && confirming === user.id) {
        const confirm = el('button', { className: 'btn btn-danger btn-sm', text: 'Confirm freeze', attrs: { type: 'button' } });
        confirm.addEventListener('click', () => changeFrozen(user, true));
        const cancel = el('button', { className: 'btn btn-secondary btn-sm', text: 'Cancel', attrs: { type: 'button' } });
        cancel.addEventListener('click', () => { confirming = null; renderRows(); });
        queueMicrotask(() => confirm.focus());
        return cell('Action', el('span', { text: 'Freeze @' + user.handle + '?' }), el('span', { className: 'cluster' }, [confirm, cancel]));
    }
    const button = el('button', { className: 'btn btn-secondary btn-sm', text: user.frozen ? 'Unfreeze' : 'Freeze', attrs: { type: 'button' } });
    button.addEventListener('click', () => {
        if (user.frozen) changeFrozen(user, false); // unfreezing restores access: no confirmation
        else { confirming = user.id; renderRows(); }
    });
    return cell('Action', button);
}

/** Freeze or unfreeze one user. The id sits in this closure only; the server checks the admin role again (FR-27, T22). */
async function changeFrozen(user, frozen) {
    if (working.has(user.id)) return;
    working.add(user.id);
    confirming = null;
    renderRows();
    try {
        await api.post('/api/admin/users/' + encodeURIComponent(user.id) + (frozen ? '/freeze' : '/unfreeze'));
        byId('status').textContent = '@' + user.handle + (frozen ? ' is now frozen.' : ' is now active.');
        working.delete(user.id);
        await load();
    } catch (error) {
        working.delete(user.id);
        if (!(error instanceof ApiError)) throw error;
        await load();
        byId('status').textContent = messageFor(error);
        showError(error);
    }
}

let currentItems = [];

function renderRows() {
    clear(body);
    body.append(...currentItems.map(userRow));
}

function userRow(user) {
    const created = el('time', { text: formatDate(user.createdAt) });
    created.dateTime = user.createdAt;
    return el('tr', {}, [
        cell('Handle', el('span', { className: 'user-text', text: '@' + user.handle })),
        cell('Name', el('span', { className: 'user-text', text: user.firstName + ' ' + user.lastName })),
        cell('Email', el('span', { className: 'user-text', text: user.email })),
        cell('Role', user.role === 'ADMIN'
            ? el('span', { className: 'badge badge-accent', text: 'Admin' })
            : el('span', { className: 'badge badge-neutral', text: 'User' })),
        cell('Status', user.frozen
            ? el('span', { className: 'badge badge-warning', text: 'Frozen' })
            : el('span', { className: 'badge badge-success', text: 'Active' })),
        cell('Member since', created),
        actionCell(user),
    ]);
}

function showLoading(loading) {
    loadingRow.hidden = !loading;
    card.setAttribute('aria-busy', String(loading));
    prev.disabled = loading || state.page === 0;
    if (loading) next.disabled = true;
}

/** A USER reached this page: replace the Users card with the fixed permission notice and a way back. */
function showForbidden() {
    clear(card);
    card.append(
        el('h2', { className: 'card-title', text: 'Users' }),
        el('p', { className: 'notice notice-error', text: "Error: You don't have permission to do that.", attrs: { role: 'alert' } }),
        el('a', { text: 'Back to home', attrs: { href: '/app.html' } }));
    byId('status').textContent = "You don't have permission to do that.";
}

function showError(error) {
    clear(errorBox);
    const retry = el('button', { className: 'btn btn-secondary btn-sm', text: 'Try again', attrs: { type: 'button' } });
    retry.addEventListener('click', load);
    errorBox.append(el('p', { className: 'notice notice-error', text: 'Error: ' + messageFor(error), attrs: { role: 'alert' } }), retry);
}

async function load() {
    const ticket = ++latestRequest;
    clear(errorBox);
    emptyRow.hidden = true;
    table.hidden = true;
    showLoading(true);
    try {
        const path = '/api/admin/users?q=' + encodeURIComponent(state.q) + '&page=' + state.page;
        const data = await api.get(path);
        if (ticket !== latestRequest) return;
        currentItems = data.items;
        renderRows();
        table.hidden = data.items.length === 0;
        emptyRow.hidden = data.items.length > 0;
        byId('users-page').textContent = 'Page ' + (data.page + 1);
        prev.disabled = data.page === 0;
        next.disabled = !data.hasNext;
    } catch (error) {
        if (ticket !== latestRequest) return;
        if (!(error instanceof ApiError)) throw error;
        if (error.status === 403) {
            showForbidden();
            return;
        }
        showError(error);
    } finally {
        if (ticket === latestRequest) {
            loadingRow.hidden = true;
            card.setAttribute('aria-busy', 'false');
        }
    }
}

byId('users-search-form').addEventListener('submit', (event) => {
    event.preventDefault();
    state.q = byId('users-q').value;
    state.page = 0;
    load();
});
byId('users-clear').addEventListener('click', () => {
    byId('users-q').value = '';
    state.q = '';
    state.page = 0;
    load();
});
prev.addEventListener('click', () => {
    if (state.page > 0) state.page -= 1;
    load();
});
next.addEventListener('click', () => {
    state.page += 1;
    load();
});

if (pageAllowed) load(); // no token: nav.js is already redirecting, so do not call the API
