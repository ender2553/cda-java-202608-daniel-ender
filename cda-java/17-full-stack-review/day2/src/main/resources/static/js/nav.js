// Nav bar for every page after login: shows "@handle", the Sign out button, and (for admins) the Admin link.
// Everything here is UX only. The handle and role come from displayInfo(), which merely READS the token
// without verifying it. Hiding the Admin link protects nothing: the server answers 403 for a USER
// whatever the page shows (FR-19, T25).
import { displayInfo, logout } from './auth.js';
import { byId } from './dom.js';

const info = displayInfo();

/**
 * True when this page may go on and call the API. A page script checks it first, so a visitor who is being
 * redirected never triggers a request that would only fail (no "403 flash" for an admin on the home page).
 */
export const pageAllowed = info !== null && !(info.role === 'ADMIN' && window.location.pathname.endsWith('/app.html'));

if (info === null) {
    // No token at all: a first-time visitor, not an ended session, so no ?reason=session (that is for a 401).
    window.location.replace('index.html');
} else if (!pageAllowed) {
    // Admins have no account, so the home page is not for them. (A convenience, not a rule.)
    window.location.replace('admin.html');
} else {
    byId('nav-handle').textContent = '@' + info.handle;
    const adminLink = document.getElementById('admin-link'); // only the home page has one
    if (adminLink) adminLink.hidden = info.role !== 'ADMIN';
    if (info.role === 'ADMIN') byId('brand').href = 'admin.html';
    byId('sign-out').addEventListener('click', () => {
        logout();
        window.location.assign('index.html');
    });
}
