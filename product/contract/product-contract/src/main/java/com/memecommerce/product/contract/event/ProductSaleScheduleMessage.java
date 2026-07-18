package com.memecommerce.product.contract.event;

import java.time.Instant;

public record ProductSaleScheduleMessage(
    String productId,
    String action,
    Instant saleStartAt,
    Instant saleEndAt) {}
