package com.memecommerce.order.port.delivery.usecase.result;

public record DeliveryTrackingResult(
    String carrierCode, String trackingNumber, boolean delivered, String providerStatus) {}
