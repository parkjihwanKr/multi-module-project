package com.memecommerce.settlement.domain.entity;

import java.time.Instant;

public record SettlementPolicyAcceptance(String sellerId, String policyVersion, boolean policyAccepted, Instant acceptedAt) {}
