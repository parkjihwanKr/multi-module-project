package com.memecommerce.order.infra.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.exception.OrderQueuePublishException;
import com.memecommerce.order.port.service.OrderQueueServiceV1;
import com.memecommerce.order.port.spec.OrderMessageSpec;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SqsException;

@RequiredArgsConstructor
public class OrderQueueServiceImplV1 implements OrderQueueServiceV1 {

  private final SqsClient sqs;
  private final String queueUrl;
  private final ObjectMapper om;

//  @Override
//  public void publish(OrderEventMessageSpec eventMessage){
//    try{
//      String body = om.writeValueAsString(eventMessage);
//      SendMessageRequest req = createSendMessageRequest(
//          body, eventMessage.getOrderId(), eventMessage.getEventType());
//      sqs.sendMessage(req);
//    } catch (SqsException se) {
//      throw new OrderQueuePublishException("Failed to publish order message to SQS", se);
//    } catch (JsonProcessingException jpe) {
//      throw new OrderQueuePublishException("Failed to json parsing error to SQS", jpe);
//    }
//  }

  @Override
  public void publish(OrderMessageSpec.Paid message) {
    if(message != null) {
      System.out.println("orderId : "+message.getOrderId());
      System.out.println("productId : "+message.getProductId());
      System.out.println("orderStatus : "+message.getOrderStatus());
      System.out.println("price : "+message.getPrice());
      System.out.println("eventType : "+message.getEventType());
      System.out.println("createdAt : "+message.getCreatedAt());
      System.out.println("updatedAt : "+message.getUpdatedAt());
      System.out.println("paidAt : "+message.getPaidAt());
      System.out.println("totalPrice : "+message.getTotalPrice());
      System.out.println("quantity : "+message.getRequestQuantity());
    }
    try{
      String body = om.writeValueAsString(message);
      SendMessageRequest req = createSendMessageRequest(
          body, Objects.requireNonNull(message).getOrderId(), message.getEventType());
      sqs.sendMessage(req);
    } catch (SqsException se) {
      throw new OrderQueuePublishException(OrderExceptionCode.FAILED_PUBLISH_SQS);
    } catch (JsonProcessingException jpe) {
      throw new OrderQueuePublishException(OrderExceptionCode.FAILED_PARSING_JSON);
    }
  }

  @Override
  public void publish(OrderMessageSpec.Cancelled message) {
    try{
      String body = om.writeValueAsString(message);
      SendMessageRequest req = createSendMessageRequest(
          body, message.getOrderId(), message.getEventType());
      sqs.sendMessage(req);
    } catch (SqsException se) {
      throw new OrderQueuePublishException(OrderExceptionCode.FAILED_PUBLISH_SQS);
    } catch (JsonProcessingException jpe) {
      throw new OrderQueuePublishException(OrderExceptionCode.FAILED_PARSING_JSON);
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
