package com.memecommerce.user.adapters.lambda.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.user.contract.usecase.message.UserConsumerEventQueueMessage;

public class UserConsumerEventConverter {
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  public static UserConsumerEventQueueMessage toMessage(SQSEvent.SQSMessage record){
    if (record == null || record.getBody() == null || record.getBody().isBlank()) {
      throw new IllegalArgumentException("SQS message body is required");
    }

    try {
      return OM.readValue(record.getBody(), UserConsumerEventQueueMessage.class);
    } catch (Exception e) {
      throw new IllegalArgumentException("Failed to parse product draft created message", e);
    }
  }
}
