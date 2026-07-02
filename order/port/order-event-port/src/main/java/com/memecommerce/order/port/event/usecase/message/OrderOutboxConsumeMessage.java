package com.memecommerce.order.port.event.usecase.message;

import java.util.Map;

public record OrderOutboxConsumeMessage(
    //
    String messageId,
    String receiptHandle,
    /*
    * "{\"outboxId\":\"obx#order#o-20260213-0002\",\"type\":\"ORDER_REFUND_REQUESTED\",
    * \"orderId\":\"o-20260213-0002\",\"paymentId\":\"o-20260213-0002\",\"amount\":45000,
    * \"currency\":\"KRW\"}",
    * */
    String rawBody,
    Map<String, Object> envelope
) {}
