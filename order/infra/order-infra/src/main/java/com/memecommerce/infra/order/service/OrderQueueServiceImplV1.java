package com.memecommerce.infra.order.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.domain.converter.OrderPaidMessageSpec;
import com.memecommerce.order.domain.service.OrderQueueServiceV1;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SqsException;

@RequiredArgsConstructor
public class OrderQueueServiceImplV1 implements OrderQueueServiceV1 {

  private final SqsClient sqs;
  private final String queueUrl;
  private final ObjectMapper om;

  @Override
  public void publish(OrderPaidMessageSpec message) {
    try {
      String body = om.writeValueAsString(message);

      SendMessageRequest req = SendMessageRequest.builder()
          .queueUrl(queueUrl)
          .messageBody(body)
          .messageGroupId(message.getOrderId())
          .messageDeduplicationId(
              message.getOrderId() + ":" + message.getEventType())
          .build();

      sqs.sendMessage(req);
    } catch (SqsException se) {
      throw new IllegalStateException("Failed to publish order message to SQS", se);
    } catch (JsonProcessingException jpe) {
      throw new IllegalStateException("Failed to json parsing error to SQS", jpe);
    }
  }
}
