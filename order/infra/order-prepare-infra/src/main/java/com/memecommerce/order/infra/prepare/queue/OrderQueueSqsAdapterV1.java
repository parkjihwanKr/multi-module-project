package com.memecommerce.order.infra.prepare.queue;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

/** FIFO 전송만 담당한다. 중복 주문 판단은 접수 저장소와 service가 담당한다. */
public final class OrderQueueSqsAdapterV1 {
  private final SqsClient sqs;
  private final String queueUrl;
  public OrderQueueSqsAdapterV1(SqsClient sqs, String queueUrl) {
    this.sqs = sqs;
    this.queueUrl = queueUrl;
  }
  public void publish(String id, String group, String payload) {
    sqs.sendMessage(SendMessageRequest.builder().queueUrl(queueUrl).messageGroupId(group)
        .messageDeduplicationId(id).messageBody(payload).build());
  }
}
