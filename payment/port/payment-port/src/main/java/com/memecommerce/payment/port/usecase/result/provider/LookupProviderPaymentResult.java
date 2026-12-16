package com.memecommerce.payment.port.usecase.result.provider;

public record LookupProviderPaymentResult(
    String orderId,
    String paymentKey,
    String status,
    Long amount,
    String currency,
    String method,
    String approvedAt,
    String receipt) {}
