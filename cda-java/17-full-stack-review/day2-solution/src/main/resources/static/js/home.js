// Home page (Day 2): the balance card and "Find people". Everything shown here comes from the protected
// API and goes onto the page with textContent (via el), never as markup (NFR-06, T13).
import { api, ApiError } from './api.js';
import { displayInfo } from './auth.js';
import { el, clear, byId } from './dom.js';
import { formatMoney } from './format.js';
import { messageFor } from './errors.js';
import { pageAllowed } from './nav.js';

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

// ---------- Find people ----------

const searchInput = byId('search-q');
const results = byId('search-results');
let latestRequest = 0; // a slow old answer must not overwrite a newer one
let pauseTimer = null;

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
        results.append(...people.map((person) => resultRow(person, ownHandle)));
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
if (pageAllowed) loadBalance();
