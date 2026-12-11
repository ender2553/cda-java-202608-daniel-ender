// Registration form. Client checks are UX only: the server checks everything again (FR-10).
import { api, ApiError } from './api.js';
import { el, clear, byId } from './dom.js';

const FIELDS = ['handle', 'firstName', 'lastName', 'email', 'password'];
const form = byId('register-form');
const submitButton = byId('submit');

/** Quick checks so people get fast feedback. Returns field -> message (empty when fine). */
function checkForm(values) {
    const problems = {};
    for (const name of FIELDS) {
        if (values[name].trim() === '') problems[name] = 'This field is required.';
    }
    if (!problems.handle && !/^[A-Za-z0-9_]{3,20}$/.test(values.handle)) {
        problems.handle = 'Use 3 to 20 letters, numbers, or underscores.';
    }
    if (!problems.email && values.email.split('@').length !== 2) {
        problems.email = 'Enter a valid email address.';
    }
    if (!problems.password && values.password.length < 12) {
        problems.password = 'Use at least 12 characters.';
    }
    return problems;
}

function readForm() {
    return Object.fromEntries(FIELDS.map((name) => [name, byId(name).value]));
}

function clearErrors() {
    for (const name of FIELDS) {
        const box = byId(name + '-error');
        clear(box);
        box.hidden = true;
        byId(name).removeAttribute('aria-invalid');
        byId(name).classList.remove('is-invalid');
    }
    clear(byId('form-notice'));
}

function setBusy(busy) {
    submitButton.disabled = busy;
    submitButton.classList.toggle('is-loading', busy);
    submitButton.setAttribute('aria-busy', String(busy));
    submitButton.textContent = busy ? 'Creating account...' : 'Create account';
    for (const name of FIELDS) byId(name).readOnly = busy; // readonly keeps the value readable
}

/** Show one message under its field. The message comes from the server: text only. */
function showFieldError(name, message) {
    const box = byId(name + '-error');
    clear(box);
    box.append(el('span', { text: 'Error: ' + message })); // el() uses textContent: a server string can never become markup
    box.hidden = false;
    const input = byId(name);
    input.setAttribute('aria-invalid', 'true');
    input.classList.add('is-invalid');
}

// Built by hand (createElement + textContent) so it works before the live-coded el() helper exists.
function showFormNotice(message) {
    const notice = document.createElement('p');
    notice.className = 'notice notice-error';
    notice.textContent = 'Error: ' + message;
    notice.tabIndex = -1; // focusable by script only, not a Tab stop
    byId('form-notice').append(notice);
    // The submit button was disabled in flight, so focus would drop to <body>. Field errors move it on again.
    notice.focus();
}

function focusFirstInvalid() {
    const first = FIELDS.find((name) => byId(name).getAttribute('aria-invalid') === 'true');
    if (first) byId(first).focus();
}

function showSuccess() {
    byId('register-card').hidden = true;
    const panel = byId('success-panel');
    panel.hidden = false;
    byId('success-title').focus();
    byId('status').textContent = 'Success: Your account is ready.';
}

/** Turn a failed call into messages on the page. */
function showFailure(error) {
    if (!(error instanceof ApiError)) throw error;
    if (error.code === 'VALIDATION_FAILED') {
        for (const [name, message] of Object.entries(error.errors)) {
            if (FIELDS.includes(name)) showFieldError(name, message);
        }
        if (FIELDS.some((name) => byId(name).getAttribute('aria-invalid') === 'true')) {
            showFormNotice('Please fix the highlighted fields.');
            focusFirstInvalid();
        } else {
            // 400 with no field messages (for example a body the server could not read): nothing to highlight.
            showFormNotice("We couldn't read that request. Please try again.");
        }
    } else if (error.code === 'CONFLICT') {
        showFormNotice('That handle or email is already registered.'); // form level: does not say which
    } else if (error.status >= 500) {
        showFormNotice('Something went wrong on our side. Please try again. Reference: ' + (error.correlationId ?? 'none'));
    } else {
        showFormNotice(error.detail);
    }
}

async function onSubmit(event) {
    event.preventDefault();
    if (submitButton.disabled) return; // a second click while a request is in flight does nothing
    clearErrors();
    const values = readForm();
    const problems = checkForm(values);
    if (Object.keys(problems).length > 0) {
        for (const [name, message] of Object.entries(problems)) showFieldError(name, message);
        focusFirstInvalid();
        return;
    }
    setBusy(true);
    try {
        await api.post('/api/auth/register', values);
        byId('password').value = ''; // never leave the password sitting in the page
        showSuccess();
    } catch (error) {
        showFailure(error);
    } finally {
        setBusy(false);
    }
}

form.addEventListener('submit', onSubmit);
byId('show-password').addEventListener('change', (event) => {
    byId('password').type = event.target.checked ? 'text' : 'password';
});
byId('handle').focus();
