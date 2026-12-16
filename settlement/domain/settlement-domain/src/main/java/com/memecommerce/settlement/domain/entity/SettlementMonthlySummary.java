package com.memecommerce.settlement.domain.entity;

public record SettlementMonthlySummary(String id, Long saleAmount, Long commission, Long sellerProceeds, Long pendingAmount, Long paidAmount) {}
