package com.memecommerce.settlement.domain.entity;

import java.time.Instant;

public record SettlementSnapshot(String orderId, String lineId, String sellerId, String productId,
    String policyVersion, int ratePercent, Instant orderedAt, SettlementAmounts amounts) {}
