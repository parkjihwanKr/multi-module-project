package com.memecommerce.order.port.delivery.usecase.result;

public record AutoConfirmCompletedOrderResult(
    String orderId, String status, boolean transitioned) {}
