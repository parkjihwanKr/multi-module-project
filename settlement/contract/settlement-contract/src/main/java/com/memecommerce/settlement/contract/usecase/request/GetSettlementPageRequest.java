package com.memecommerce.settlement.contract.usecase.request;

import java.time.YearMonth;

public record GetSettlementPageRequest(String sellerId, YearMonth month, String cursor) {}
