package com.memecommerce.settlement.contract.usecase.response;

public record SettlementPolicyResponse(String version, int ratePercent, String effectiveAt, boolean accepted, String documentUrl) {}
