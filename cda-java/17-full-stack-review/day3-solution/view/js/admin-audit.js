// Admin page, Audit log card (FR-29): paged, newest first, filter by action and actor handle. Read-only: the log is
// append-only, so there is no edit or delete control anywhere. Every value (handles, reason codes) is shown with
// textContent via el(). The server decides who may call this: a USER gets 403 and sees the notice below (FR-19, T25).
import { api, ApiError } from './api.js';
import { el, clear, byId } from './dom.js';
import { formatTimeWithSeconds, actionLabel, targetLabel } from './format.js';
import { messageFor } from './errors.js';
import { pageAllowed } from './nav.js';

const state = { action: '', actor: '', page: 0 };
let latestRequest = 0;
let forbidden = false; // after a 403 the card holds only the notice: the other elements are gone

function cell(label, ...content) {
    return el('td', { attrs: { 'data-label': label } }, content); // the label is a fixed literal from this file
}

/** One audit row. Actor and target come from the database; the action is looked up in a fixed map. */
export function auditRow(event) {
    const time = el('time', { text: formatTimeWithSeconds(event.occurredAt) });
    time.dateTime = event.occurredAt;
    return el('tr', {}, [
        cell('Time', time),
        cell('Actor', event.actorHandle === null || event.actorHandle === undefined
            ? el('span', { className: 'hint', text: '(unknown)' })
            : el('span', { className: 'user-text', text: '@' + event.actorHandle })),
        cell('Action', el('span', { text: actionLabel(event.action) })),
        cell('Target', el('span', { className: 'user-text', text: targetLabel(event.targetType, event.targetId) })),
        cell('Outcome', event.outcome === 'SUCCESS'
            ? el('span', { className: 'badge badge-success', text: 'Success' })
            : el('span', { className: 'badge badge-danger', text: 'Failure' })),
        cell('Reason', el('code', { text: event.reasonCode ?? '-' })),
    ]);
}

function showForbidden() {
    forbidden = true;
    const card = byId('audit-card');
    clear(card);
    card.append(
        el('h2', { className: 'card-title', text: 'Audit log' }),
        el('p', { className: 'notice notice-error', text: "Error: You don't have permission to do that.", attrs: { role: 'alert' } }));
}

async function load() {
    if (forbidden) return;
    const ticket = ++latestRequest;
    clear(byId('audit-error'));
    byId('audit-empty').hidden = true;
    byId('audit-table').hidden = true;
    byId('audit-loading').hidden = false;
    byId('audit-card').setAttribute('aria-busy', 'true');
    byId('audit-prev').disabled = true;
    byId('audit-next').disabled = true;
    try {
        const path = '/api/admin/audit?action=' + encodeURIComponent(state.action)
            + '&actor=' + encodeURIComponent(state.actor) + '&page=' + state.page;
        const data = await api.get(path);
        if (ticket !== latestRequest) return;
        clear(byId('audit-body'));
        byId('audit-body').append(...data.items.map(auditRow));
        byId('audit-table').hidden = data.items.length === 0;
        byId('audit-empty').hidden = data.items.length > 0;
        byId('audit-page').textContent = 'Page ' + (data.page + 1);
        byId('audit-prev').disabled = data.page === 0;
        byId('audit-next').disabled = !data.hasNext;
    } catch (error) {
        if (ticket !== latestRequest) return;
        if (!(error instanceof ApiError)) throw error;
        if (error.status === 403) {
            showForbidden();
            return;
        }
        const retry = el('button', { className: 'btn btn-secondary btn-sm', text: 'Try again', attrs: { type: 'button' } });
        retry.addEventListener('click', load);
        const message = error.status === 400 ? 'Check the filter values.' : messageFor(error);
        byId('audit-error').append(el('p', { className: 'notice notice-error', text: 'Error: ' + message, attrs: { role: 'alert' } }), retry);
    } finally {
        if (ticket === latestRequest && !forbidden) {
            byId('audit-loading').hidden = true;
            byId('audit-card').setAttribute('aria-busy', 'false');
        }
    }
}

if (pageAllowed) {
    byId('audit-form').addEventListener('submit', (event) => {
        event.preventDefault();
        state.action = byId('audit-action').value;
        state.actor = byId('audit-actor').value.trim();
        state.page = 0;
        load();
    });
    byId('audit-reset').addEventListener('click', () => {
        byId('audit-action').value = '';
        byId('audit-actor').value = '';
        state.action = '';
        state.actor = '';
        state.page = 0;
        load();
    });
    byId('audit-prev').addEventListener('click', () => {
        if (state.page > 0) state.page -= 1;
        load();
    });
    byId('audit-next').addEventListener('click', () => {
        state.page += 1;
        load();
    });
    load();
}
