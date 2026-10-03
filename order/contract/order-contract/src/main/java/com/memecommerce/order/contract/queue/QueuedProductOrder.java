package com.memecommerce.order.contract.queue;

public record QueuedProductOrder(
    String requestId, String orderedSub, String productId, String requestBody) {}
