// Home page, Activity card (FR-16, FR-26): the caller's own payments, newest first, 20 per page. Every value
// from the server (handles, memos) goes in with textContent via el(), never as markup, so a memo of
// <script>alert(1)</script> is shown as literal text (T13, T38). The CSP is the second wall behind this one.
import { api, ApiError } from './api.js';
import { el, clear, byId } from './dom.js';
import { formatSignedMoney, formatTime } from './format.js';
import { messageFor } from './errors.js';
import { onMoneyMoved } from './account-state.js';
import { pageAllowed } from './nav.js';

const LONG_MEMO = 80;
const state = { page: 0 };
let latestRequest = 0;

/** "Show full memo" for memos over 80 characters: toggles the clamp class (UI-Spec 2.6). */
function withExpander(memoNode, memo) {
    const box = el('div', { className: 'stack' }, [memoNode]);
    if (memo.length > LONG_MEMO) {
        const toggle = el('button', { className: 'btn btn-secondary btn-sm', text: 'Show full memo', attrs: { type: 'button', 'aria-expanded': 'false' } });
        toggle.addEventListener('click', () => {
            const open = memoNode.classList.toggle('is-expanded');
            toggle.textContent = open ? 'Show less' : 'Show full memo';
            toggle.setAttribute('aria-expanded', String(open));
        });
        box.append(toggle);
    }
    return box;
}

/** The memo line of one row, or null when there is no memo. */
export function memoBlock(memo) {
    if (memo === null || memo === undefined || memo === '') return null;
    // el() sets textContent: the memo is TEXT, whatever characters it holds (T38).
    const text = el('p', { className: 'user-text user-text--clamp', text: memo });
    return withExpander(text, memo);
}

/** One feed row. Handles are shown as "@" + handle, added here, never stored with it. */
export function feedRow(tx) {
    const isTopup = tx.type === 'TOPUP';
    const title = isTopup ? 'Added from ' + tx.sourceLabel
        : (tx.direction === 'OUT' ? 'Sent to @' : 'Received from @') + tx.counterpartyHandle;
    const time = el('time', { text: formatTime(tx.createdAt) });
    time.dateTime = tx.createdAt;
    const line1 = el('div', { className: 'cluster' }, [
        el('span', { className: 'user-text', text: title }),
        ...(isTopup ? [el('span', { className: 'badge badge-warning', text: 'Simulated' })] : []),
        el('span', { className: 'amount ' + (tx.direction === 'OUT' ? 'amount-out' : 'amount-in'), text: formatSignedMoney(tx.amount, tx.direction) }),
    ]);
    const line2 = el('div', { className: 'cluster' }, [time, el('span', { className: 'badge badge-success', text: 'Completed' })]);
    const memo = memoBlock(tx.memo);
    return el('li', { className: 'list-row stack' }, memo === null ? [line1, line2] : [line1, line2, memo]);
}

const loadingRow = () => byId('activity-loading');
const prev = () => byId('activity-prev');
const next = () => byId('activity-next');

async function load() {
    const ticket = ++latestRequest;
    clear(byId('activity-error'));
    byId('activity-empty').hidden = true;
    loadingRow().hidden = false;
    byId('activity-card').setAttribute('aria-busy', 'true');
    prev().disabled = true;
    next().disabled = true;
    try {
        const data = await api.get('/api/me/transactions?page=' + state.page);
        if (ticket !== latestRequest) return;
        const list = byId('activity-list');
        clear(list);
        list.append(...data.items.map(feedRow));
        byId('activity-empty').hidden = data.items.length > 0 || data.page > 0;
        byId('activity-page').textContent = 'Page ' + (data.page + 1);
        prev().disabled = data.page === 0;
        next().disabled = !data.hasNext;
    } catch (error) {
        if (ticket !== latestRequest) return;
        if (!(error instanceof ApiError)) throw error;
        const retry = el('button', { className: 'btn btn-secondary btn-sm', text: 'Try again', attrs: { type: 'button' } });
        retry.addEventListener('click', load);
        byId('activity-error').append(el('p', { className: 'notice notice-error', text: 'Error: ' + messageFor(error), attrs: { role: 'alert' } }), retry);
    } finally {
        if (ticket === latestRequest) {
            loadingRow().hidden = true;
            byId('activity-card').setAttribute('aria-busy', 'false');
        }
    }
}

if (pageAllowed) {
    prev().addEventListener('click', () => {
        if (state.page > 0) state.page -= 1;
        load();
    });
    next().addEventListener('click', () => {
        state.page += 1;
        load();
    });
    onMoneyMoved(() => {
        state.page = 0; // the new payment is on the first page
        load();
    });
    load();
}
