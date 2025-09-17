package com.memecommerce.user.api.auth.dto;

public record Tokens(
    String accessToken, String idToken, String refreshToken, int expiresInSec) {}