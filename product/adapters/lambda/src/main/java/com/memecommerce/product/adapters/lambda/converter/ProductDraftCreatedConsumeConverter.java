package com.memecommerce.product.adapters.lambda.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.product.port.usecase.sqs.event.ProductDraftCreatedQueueMessage;

public final class ProductDraftCreatedConsumeConverter {
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  private ProductDraftCreatedConsumeConverter() {}

  public static ProductDraftCreatedQueueMessage toMessage(SQSEvent.SQSMessage record) {
    if (record == null || record.getBody() == null || record.getBody().isBlank()) {
      throw new IllegalArgumentException("SQS message body is required");
    }

    try {
      return OM.readValue(record.getBody(), ProductDraftCreatedQueueMessage.class);
    } catch (Exception e) {
      throw new IllegalArgumentException("Failed to parse product draft created message", e);
    }
  }
}
