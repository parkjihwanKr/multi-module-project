package com.memecommerce.settlement.contract.usecase.request;

import java.time.Instant;
import java.math.BigDecimal;

public record CaptureOrderSettlementRequest(String orderId, String lineId, String sellerId, String productId, Instant orderedAt,
    BigDecimal saleAmount, Instant confirmedAt) {}
