package com.peerpay.security;

import com.peerpay.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * The ONE place that answers "who is calling?". The answer is the verified token's subject, so no
 * controller ever reads an id from a path, a query string or a body (FR-15, T23). Services and
 * repositories receive this id as a plain argument and put it in the WHERE clause.
 */
@Component
public class CurrentUser {

    /** The caller's user id, from the JWT `sub` claim that the filter chain already verified. */
    public long id() {
        // TODO D2-L07: CurrentUser.id (identity comes from the token)
        throw new UnsupportedOperationException("TODO D2-L07");
    }
}
