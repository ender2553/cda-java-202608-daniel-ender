// Where the token lives on the client: sessionStorage (Architecture 1.3). It survives page loads inside
// one tab and disappears when the tab closes. Any script on this origin can read it (T26). The protection is
// textContent-only rendering, the CSP header (SecurityConfig) and the 15-minute expiry.

// TODO D3-L01: auth.js token storage and display info
export const saveToken = () => {}; export const getToken = () => null; export const clearToken = () => {}; export const logout = () => {}; export const displayInfo = () => null; // stub: nothing is stored, so every page behaves as "not signed in"
