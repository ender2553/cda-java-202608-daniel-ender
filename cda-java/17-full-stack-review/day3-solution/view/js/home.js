// Home page: the balance card, the frozen banner (Day 3) and "Find people" with its Send / Request buttons (Day 3). Everything shown here comes from the protected
// API and goes onto the page with textContent (via el), never as markup (NFR-06, T13).
import { api, ApiError } from './api.js';
import { displayInfo } from './auth.js';
import { el, clear, byId } from './dom.js';
import { formatMoney } from './format.js';
import { messageFor } from './errors.js';
import { pageAllowed } from './nav.js';
import { isFrozen, onFrozenChange, onMoneyMoved, setFrozen } from './account-state.js';

const SEARCH_PAUSE_MS = 250;

// ---------- Balance ----------

async function loadBalance() {
    const amount = byId('balance-amount');
    const errorBox = byId('balance-error');
    clear(errorBox);
    amount.textContent = 'Loading...';
    amount.setAttribute('aria-busy', 'true');
    try {
        const account = await api.get('/api/me/account');
        amount.textContent = formatMoney(account.balance); // the string goes straight in: no arithmetic on money
    } catch (error) {
        if (!(error instanceof ApiError)) throw error;
        amount.textContent = '';
        const retry = el('button', { className: 'btn btn-secondary btn-sm', text: 'Try again', attrs: { type: 'button' } });
        retry.addEventListener('click', loadBalance);
        errorBox.append(
            el('p', { className: 'notice notice-error', text: "Error: We couldn't load your balance. " + messageFor(error), attrs: { role: 'alert' } }),
            retry);
    } finally {
        amount.removeAttribute('aria-busy');
    }
}

// ---------- Frozen banner (UI-Spec 3.4) ----------

/** Asks who I am. Only the explanation depends on it: a frozen user who re-enables a button still gets 403 from the server. */
async function loadMe() {
    try {
        const me = await api.get('/api/me');
        setFrozen(me.frozen);
    } catch (error) {
        if (!(error instanceof ApiError)) throw error; // the other cards show their own errors
    }
}

onFrozenChange((frozen) => {
    byId('frozen-banner').hidden = !frozen;
});

// ---------- Find people ----------

const searchInput = byId('search-q');
const results = byId('search-results');
let latestRequest = 0; // a slow old answer must not overwrite a newer one
let pauseTimer = null;
let actionButtons = []; // the Send / Request buttons of the current results, disabled while frozen

onFrozenChange((frozen) => {
    for (const button of actionButtons) button.disabled = frozen;
});

/** Copies the handle into a form field and moves focus there ("Send" and "Request" on a result). */
function actionButton(label, fieldId, handle) {
    const button = el('button', { className: 'btn btn-secondary btn-sm', text: label, attrs: { type: 'button' } });
    button.addEventListener('click', () => {
        const field = byId(fieldId);
        field.value = handle;
        field.focus();
    });
    actionButtons.push(button);
    return button;
}

function showSearchNotice(message) {
    const box = byId('search-notice');
    clear(box);
    if (message) box.append(el('p', { className: 'notice notice-error', text: 'Error: ' + message, attrs: { role: 'alert' } }));
}

function resultRow(person, ownHandle) {
    const row = el('li', { className: 'list-row' });
    const name = el('span', { className: 'user-text' }, [
        el('strong', { text: '@' + person.handle }),
        el('span', { text: ' ' + person.firstName + ' ' + person.lastInitial + '.' }),
    ]);
    row.append(name);
    if (ownHandle !== null && person.handle.toLowerCase() === ownHandle.toLowerCase()) {
        row.append(el('span', { className: 'badge badge-neutral', text: 'You' }));
    } else {
        row.append(el('span', { className: 'cluster' }, [
            actionButton('Send', 'send-to', person.handle),
            actionButton('Request', 'request-from', person.handle),
        ]));
    }
    return row;
}

async function runSearch() {
    const q = searchInput.value;
    const ticket = ++latestRequest;
    showSearchNotice('');
    byId('search-empty').hidden = true;
    if (q.length < 2) { // fewer than 2 characters: no call, the hint stays
        clear(results);
        byId('search-loading').hidden = true;
        return;
    }
    byId('search-loading').hidden = false;
    results.setAttribute('aria-busy', 'true');
    try {
        const people = await api.get('/api/users/search?q=' + encodeURIComponent(q));
        if (ticket !== latestRequest) return;
        const info = displayInfo();
        const ownHandle = info === null ? null : info.handle; // display only: decides the "You" badge, nothing else
        clear(results);
        actionButtons = [];
        results.append(...people.map((person) => resultRow(person, ownHandle)));
        for (const button of actionButtons) button.disabled = isFrozen(); // new buttons pick up the current state
        byId('search-empty').hidden = people.length > 0;
        byId('status').textContent = people.length === 1 ? '1 person found' : people.length + ' people found';
    } catch (error) {
        if (ticket !== latestRequest) return;
        if (!(error instanceof ApiError)) throw error;
        clear(results);
        showSearchNotice(error.status === 400 ? 'Search for 2 to 20 characters.' : messageFor(error));
    } finally {
        if (ticket === latestRequest) {
            byId('search-loading').hidden = true;
            results.removeAttribute('aria-busy');
        }
    }
}

searchInput.addEventListener('input', () => {
    clearTimeout(pauseTimer);
    pauseTimer = setTimeout(runSearch, SEARCH_PAUSE_MS); // search while typing, after a short pause
});
byId('search-form').addEventListener('submit', (event) => {
    event.preventDefault(); // Enter or the Search button: search now
    clearTimeout(pauseTimer);
    runSearch();
});

// nav.js is already sending a visitor without a token (or an admin) elsewhere: do not call the API for them.
if (pageAllowed) {
    loadBalance();
    loadMe();
    onMoneyMoved(loadBalance); // after a send, top-up or accept the balance is re-read from the server
}
