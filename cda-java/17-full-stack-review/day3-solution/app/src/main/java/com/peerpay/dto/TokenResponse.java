package com.peerpay.dto;

/** The login result (FR-11). expiresIn is in seconds. toString hides the token so it cannot be logged by accident. */
public record TokenResponse(String accessToken, String tokenType, long expiresIn) {

    @Override
    public String toString() {
        return "TokenResponse[accessToken=****, tokenType=" + tokenType + ", expiresIn=" + expiresIn + "]";
    }
}
