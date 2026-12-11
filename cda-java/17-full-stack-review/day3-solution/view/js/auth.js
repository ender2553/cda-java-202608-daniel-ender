// Where the token lives on the client: sessionStorage (Architecture 1.3). It survives page loads inside
// one tab and disappears when the tab closes. Any script on this origin can read it (T26). The protection is
// textContent-only rendering, the CSP header (SecurityConfig) and the 15-minute expiry.

// TODONED3-L01: auth.js token storage and display info
const TOKEN_KEY = 'peerpay.token';

export function saveToken(token){
    sessionStorage.setItem(TOKEN_KEY, token);
}

export function getToken() {
    return sessionStorage.getItem(TOKEN_KEY);
}

export function clearToken(){
    sessionStorage.removeItem(TOKEN_KEY);
}

export function logout() {
    clearToken();
}

export function displayInfo() {
    const token = getToken();
    if (!token) return null;
    try {
        const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
        const bytes = Uint8Array.from(atob(payload), (c) => c.charCodeAt(0));
        const claims = JSON.parse(new TextDecoder().decode(bytes));
        const roles = Array.isArray(claims.roles) ? claims.roles : [];
        return { handle: String(claims.handle ?? ''), role: roles.includes('ADMIN') ? 'ADMIN' : 'USER' };
    } catch {
        return null;
    }
}