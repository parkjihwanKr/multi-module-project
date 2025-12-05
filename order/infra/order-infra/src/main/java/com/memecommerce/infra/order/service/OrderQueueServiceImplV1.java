package com.memecommerce.infra.order.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.exception.GlobalCustomException;
import com.memecommerce.common.exception.GlobalExceptionCode;
import com.memecommerce.order.domain.converter.OrderEventMessageSpec;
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
  public void publish(OrderEventMessageSpec eventMessage){
    try{
      String body = om.writeValueAsString(eventMessage);
      SendMessageRequest req = createSendMessageRequest(
          body, eventMessage.getOrderId(), eventMessage.getEventType());
      sqs.sendMessage(req);
    } catch (SqsException se) {
      throw new GlobalCustomException(GlobalExceptionCode.FAIL_PUBLISH_SQS, "Failed to publish order message to SQS");
    } catch (JsonProcessingException jpe) {
      throw new GlobalCustomException(GlobalExceptionCode.SQS_JSON_PARSE_ERROR, "Failed to json parsing error to SQS");
    }
  }

  @Override
  public void publish(OrderPaidMessageSpec message) {
    try{
      String body = om.writeValueAsString(message);
      SendMessageRequest req = createSendMessageRequest(
          body, message.getOrderId(), message.getEventType());
      sqs.sendMessage(req);
    } catch (SqsException se) {
      throw new GlobalCustomException(GlobalExceptionCode.FAIL_PUBLISH_SQS, "Failed to publish order message to SQS");
    } catch (JsonProcessingException jpe) {
      throw new GlobalCustomException(GlobalExceptionCode.SQS_JSON_PARSE_ERROR, "Failed to json parsing error to SQS");
    }
  }

  private SendMessageRequest createSendMessageRequest(
      String body, String orderId, String eventType){
    return SendMessageRequest.builder()
        .queueUrl(queueUrl)
        .messageBody(body)
        .messageGroupId(orderId)
        .messageDeduplicationId(orderId + ":" + eventType)
        .build();
  }
}
