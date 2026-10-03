package com.memecommerce.order.contract.queue;

public record QueuedProductOrderStatus(
    String requestId, String status, String orderId, String errorCode) {}
