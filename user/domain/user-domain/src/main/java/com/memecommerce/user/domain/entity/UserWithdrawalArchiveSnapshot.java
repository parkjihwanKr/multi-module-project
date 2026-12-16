package com.memecommerce.user.domain.entity;

public record UserWithdrawalArchiveSnapshot(
    int schemaVersion,
    String sub,
    String userId,
    String publicId,
    String provider,
    String role,
    Long createdAt,
    long withdrawnAt) {}
