package com.memecommerce.settlement.contract.usecase.request;

public record AcceptSettlementPolicyRequest(String userId, String policyVersion, boolean policyAccepted) {}
