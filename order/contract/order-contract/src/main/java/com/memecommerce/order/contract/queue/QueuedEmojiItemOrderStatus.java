package com.memecommerce.order.contract.queue;

public record QueuedEmojiItemOrderStatus(
    String requestId, String status, String orderId, String errorCode) {}
