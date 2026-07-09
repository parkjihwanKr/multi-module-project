package com.memecommerce.product.adapters.lambda.consumer.event.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.contract.event.ProductConsumerEventQueueMessage;

public final class ProductConsumerEventConverter {
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  private ProductConsumerEventConverter() {}

  public static ProductConsumerEventQueueMessage toMessage(SQSEvent.SQSMessage record) {
    if (record == null || record.getBody() == null || record.getBody().isBlank()) {
      throw new IllegalArgumentException("SQS message body is required");
    }

    try {
      return OM.readValue(record.getBody(), ProductConsumerEventQueueMessage.class);
    } catch (Exception e) {
      throw new IllegalArgumentException("Failed to parse product draft created message", e);
    }
  }
}
