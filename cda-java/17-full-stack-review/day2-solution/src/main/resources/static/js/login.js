// Sign-in form. Client checks are UX only: the server decides (FR-10, FR-13).
import { api, ApiError } from './api.js';
import { saveToken, displayInfo } from './auth.js';
import { el, clear, byId } from './dom.js';
import { messageFor } from './errors.js';

const form = byId('login-form');
const submitButton = byId('submit');
const FIELDS = ['handle', 'password'];

// The page may be opened as index.html?reason=session after a 401. The query value only SELECTS one of
// our own fixed sentences; it is never printed, so a crafted link cannot put text on the page (T13).
const REASONS = { session: 'Your session ended. Please sign in again.' };
const reason = new URLSearchParams(window.location.search).get('reason');
if (reason !== null && Object.hasOwn(REASONS, reason)) {
    byId('session-notice').append(el('p', { className: 'notice notice-info', text: 'Note: ' + REASONS[reason] }));
}

function setBusy(busy) {
    submitButton.disabled = busy;
    submitButton.classList.toggle('is-loading', busy);
    submitButton.setAttribute('aria-busy', String(busy));
    submitButton.textContent = busy ? 'Signing in...' : 'Sign in';
    for (const name of FIELDS) byId(name).readOnly = busy; // readonly keeps the value readable
}

// Built by hand with createElement and textContent: no markup is ever built from text.
function showFormNotice(message) {
    const notice = document.createElement('p');
    notice.className = 'notice notice-error';
    notice.textContent = 'Error: ' + message;
    notice.tabIndex = -1; // focusable by script only, not a Tab stop
    clear(byId('form-notice'));
    byId('form-notice').append(notice);
    notice.focus();
}

/** Turn a failed call into one message. Same text for unknown handle, wrong password and locked account (T20). */
function showFailure(error) {
    if (!(error instanceof ApiError)) throw error;
    if (error.code === 'INVALID_CREDENTIALS') {
        showFormNotice('Invalid credentials.'); // no attempt counter, no lockout hint
        byId('password').value = ''; // the handle stays, the password does not
        byId('password').focus();
    } else {
        showFormNotice(messageFor(error));
    }
}

async function onSubmit(event) {
    event.preventDefault();
    if (submitButton.disabled) return; // a second click while a request is in flight does nothing
    clear(byId('form-notice'));
    const handle = byId('handle').value.trim(); // a pasted handle often carries a trailing space
    const password = byId('password').value;
    if (handle === '' || password === '') {
        showFormNotice('Enter your handle and password.');
        return;
    }
    setBusy(true);
    try {
        const token = await api.post('/api/auth/login', { handle, password });
        saveToken(token.accessToken);
        // The role in the token only picks the landing page (UX). The server still checks every call.
        const info = displayInfo();
        window.location.assign(info !== null && info.role === 'ADMIN' ? 'admin.html' : 'app.html');
    } catch (error) {
        setBusy(false);
        showFailure(error);
    }
}

form.addEventListener('submit', onSubmit);
byId('show-password').addEventListener('change', (event) => {
    byId('password').type = event.target.checked ? 'text' : 'password';
});
byId('handle').focus();
