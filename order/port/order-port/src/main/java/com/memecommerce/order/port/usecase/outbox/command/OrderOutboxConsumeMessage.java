package com.memecommerce.order.port.usecase.outbox.command;

import java.util.Map;

public record OrderOutboxConsumeMessage(
    //
    String messageId,
    // AWS SQS媛 二쇰뒗 媛?
    String receiptHandle,
    // envelope????以꾨줈 ?꾨옒? 媛숈씠 ?쒓린
    /*
    * "{\"outboxId\":\"obx#order#o-20260213-0002\",\"type\":\"ORDER_REFUND_REQUESTED\",
    * \"orderId\":\"o-20260213-0002\",\"paymentId\":\"o-20260213-0002\",\"amount\":45000,
    * \"currency\":\"KRW\"}",
    * */
    String rawBody,
    // ?닿? ?먰븯??key, value濡???ν븳 媛?
    Map<String, Object> envelope
) {}
