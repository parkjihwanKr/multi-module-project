package com.memecommerce.order.port.usecase.outbox.command;

import java.util.Map;

public record OrderOutboxConsumeMessage(
    //
    String messageId,
    // AWS SQS가 주는 값
    String receiptHandle,
    // envelope을 한 줄로 아래와 같이 표기
    /*
    * "{\"outboxId\":\"obx#order#o-20260213-0002\",\"type\":\"ORDER_REFUND_REQUESTED\",
    * \"orderId\":\"o-20260213-0002\",\"paymentId\":\"o-20260213-0002\",\"amount\":45000,
    * \"currency\":\"KRW\"}",
    * */
    String rawBody,
    // 내가 원하는 key, value로 저장한 값
    Map<String, Object> envelope
) {}
