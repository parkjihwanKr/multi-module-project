package com.memecommerce.platform.adapters.lambda.payment.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.payment.port.usecase.outbox.ConsumePaymentOutboxCommand;
import com.memecommerce.payment.port.usecase.sqs.event.ConsumePaymentOutboxEvent;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import java.util.List;

public final class PaymentOutboxConsumeConverter {

  private static final ObjectMapper OM = JsonMapperFactory.defaultAddUnknownProperties();

  private PaymentOutboxConsumeConverter() {}

  public static ConsumePaymentOutboxCommand toCommand(SQSEvent.SQSMessage record) {
    if (record == null)
      throw new IllegalArgumentException("record is required");

    String body = record.getBody();
    if (body == null || body.isBlank())
      throw new IllegalArgumentException("SQS body is blank");

    ConsumePaymentOutboxEvent evt = parse(body);
    return ConsumePaymentOutboxCommand.of(List.of(evt));
  }

  private static ConsumePaymentOutboxEvent parse(String body) {
    try {
      return OM.readValue(body, ConsumePaymentOutboxEvent.class);
    } catch (Exception e) {
      throw new IllegalArgumentException(
          "Failed to parse SQS body: " + safeSnippet(body), e);
    }
  }

  private static String safeSnippet(String body) {
    int max = Math.min(body.length(), 200);
    return body.substring(0, max);
  }
}
