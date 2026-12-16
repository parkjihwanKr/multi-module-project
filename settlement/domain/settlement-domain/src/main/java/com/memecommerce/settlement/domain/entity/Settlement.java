package com.memecommerce.settlement.domain.entity;

public record Settlement(String id, String orderId, String productId, String policyVersion,
    Integer ratePercent, Long saleAmount, Long commission, Long sellerProceeds,
    String confirmedAt, SettlementPayoutStatus payoutStatus, String paidAt) {}
