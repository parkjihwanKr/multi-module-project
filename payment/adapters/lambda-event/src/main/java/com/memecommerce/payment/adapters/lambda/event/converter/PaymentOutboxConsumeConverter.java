package com.memecommerce.payment.adapters.lambda.event.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.payment.contract.event.ConsumePaymentOutboxEvent;
import com.memecommerce.payment.contract.event.PaymentOutboxQueueMessage;
import com.memecommerce.payment.contract.usecase.request.ConsumePaymentOutboxRequest;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.List;

public final class PaymentOutboxConsumeConverter {

  private static final ObjectMapper OM = JsonMapperFactory.defaultAddUnknownProperties();

  private PaymentOutboxConsumeConverter() {}

  public static ConsumePaymentOutboxRequest toRequest(SQSEvent.SQSMessage record) {
    if (record == null)
      throw new IllegalArgumentException("record is required");

    String body = record.getBody();
    if (body == null || body.isBlank())
      throw new IllegalArgumentException("SQS body is blank");

    ConsumePaymentOutboxEvent evt = parse(body);
    return ConsumePaymentOutboxRequest.of(List.of(evt));
  }

  private static ConsumePaymentOutboxEvent parse(String body) {
    try {
      PaymentOutboxQueueMessage message = OM.readValue(body, PaymentOutboxQueueMessage.class);
      return new ConsumePaymentOutboxEvent(
          message.outboxId(),
          message.eventType(),
          message.paymentId(),
          message.targetType(),
          message.targetId(),
          message.orderId(),
          message.orderedSub(),
          message.idempotencyKey());
    } catch (JsonProcessingException e) {
      throw new IllegalArgumentException(
          "Failed to parse SQS body: " + safeSnippet(body), e);
    }
  }

  private static String safeSnippet(String body) {
    int max = Math.min(body.length(), 200);
    return body.substring(0, max);
  }
}
