package com.memecommerce.commerce.catalog.adatpers.lambda.consumer.event.converter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.contract.event.CommerceCatalogOutboxQueueMessage;
import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.ProjectCommerceCatalogCommand;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.time.DateTimeException;
import java.time.Instant;

public final class CommerceCatalogOutboxConsumerCommandConverter {
  private static final ObjectMapper OBJECT_MAPPER = JsonMapperFactory.defaultMapper();

  private CommerceCatalogOutboxConsumerCommandConverter() {}

  public static ProjectCommerceCatalogCommand toCommand(String body) {
    CommerceCatalogOutboxQueueMessage message = parseMessage(body);
    return ProjectCommerceCatalogCommand.of(
        message.outboxId(),
        message.sourceType(),
        message.sourceId(),
        message.eventType(),
        message.payloadJson(),
        parseInstant(message.occurredAt()));
  }

  private static CommerceCatalogOutboxQueueMessage parseMessage(String body) {
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("SQS message body must not be blank");
    }
    try {
      return OBJECT_MAPPER.readValue(body, CommerceCatalogOutboxQueueMessage.class);
    } catch (Exception exception) {
      throw new IllegalArgumentException("Invalid commerce catalog outbox queue message", exception);
    }
  }

  private static Instant parseInstant(String value) {
    try {
      return Instant.parse(value);
    } catch (DateTimeException exception) {
      throw new IllegalArgumentException("occurredAt must be a valid ISO-8601 instant", exception);
    }
  }
}
