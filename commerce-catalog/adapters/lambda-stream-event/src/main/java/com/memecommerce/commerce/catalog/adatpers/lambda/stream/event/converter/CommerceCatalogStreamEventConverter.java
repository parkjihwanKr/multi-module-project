package com.memecommerce.commerce.catalog.adatpers.lambda.stream.event.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.commerce.catalog.port.stream.event.usecase.command.ProjectCommerceCatalogCommand;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

public final class CommerceCatalogStreamEventConverter {

  private static final String INSERT = "INSERT";
  private static final String FIELD_ID = "id";
  private static final String FIELD_SOURCE_TYPE = "sourceType";
  private static final String FIELD_SOURCE_ID = "sourceId";
  private static final String FIELD_EVENT_TYPE = "eventType";
  private static final String FIELD_PAYLOAD = "payload";
  private static final String FIELD_CREATED_AT = "createdAt";

  private CommerceCatalogStreamEventConverter() {
  }

  public static Optional<ProjectCommerceCatalogCommand> toCommand(
      DynamodbEvent.DynamodbStreamRecord record) {
    if (record == null || !INSERT.equals(record.getEventName())) {
      return Optional.empty();
    }
    if (record.getDynamodb() == null || record.getDynamodb().getNewImage() == null) {
      throw new IllegalArgumentException("DynamoDB stream newImage must not be null");
    }

    Map<String, AttributeValue> image = record.getDynamodb().getNewImage();
    return Optional.of(ProjectCommerceCatalogCommand.of(
        requiredString(image, FIELD_ID),
        requiredString(image, FIELD_SOURCE_TYPE),
        requiredString(image, FIELD_SOURCE_ID),
        requiredString(image, FIELD_EVENT_TYPE),
        requiredString(image, FIELD_PAYLOAD),
        Instant.parse(requiredString(image, FIELD_CREATED_AT))));
  }

  private static String requiredString(Map<String, AttributeValue> image, String field) {
    AttributeValue value = image.get(field);
    if (value == null || value.getS() == null || value.getS().isBlank()) {
      throw new IllegalArgumentException(field + " must not be blank");
    }
    return value.getS();
  }

}
