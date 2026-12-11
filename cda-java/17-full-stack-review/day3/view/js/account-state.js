// A tiny hub so the page's modules can tell each other two things without knowing about one another:
//   1. the account is frozen (or not), learned from GET /api/me;
//   2. money moved (a send, top-up or accept succeeded), so balance, feed and requests should reload.
// No framework, no DOM. Everything shown after either event is re-read from the server (no browser arithmetic).

const frozenListeners = [];
const movedListeners = [];
const requestListeners = [];
let frozen = false;

export function isFrozen() {
    return frozen;
}

/** Call fn now and again whenever the frozen flag is set. */
export function onFrozenChange(fn) {
    frozenListeners.push(fn);
    fn(frozen);
}

export function setFrozen(value) {
    frozen = Boolean(value);
    for (const fn of frozenListeners) fn(frozen);
}

export function onMoneyMoved(fn) {
    movedListeners.push(fn);
}

export function moneyMoved() {
    for (const fn of movedListeners) fn();
}

/** A request was created, answered or cancelled: the requests list should reload. */
export function onRequestsChanged(fn) {
    requestListeners.push(fn);
}

export function requestsChanged() {
    for (const fn of requestListeners) fn();
}
