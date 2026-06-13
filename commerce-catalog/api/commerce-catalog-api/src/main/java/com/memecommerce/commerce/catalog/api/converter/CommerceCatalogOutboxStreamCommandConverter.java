package com.memecommerce.commerce.catalog.api.converter;

import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.commerce.catalog.port.usecase.command.ProjectCommerceCatalogCommand;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

public final class CommerceCatalogOutboxStreamCommandConverter {

  private static final String FIELD_ID = "id";
  private static final String FIELD_SOURCE_TYPE = "sourceType";
  private static final String FIELD_SOURCE_ID = "sourceId";
  private static final String FIELD_EVENT_TYPE = "eventType";
  private static final String FIELD_PAYLOAD = "payload";
  private static final String FIELD_CREATED_AT = "createdAt";

  private CommerceCatalogOutboxStreamCommandConverter() {
  }

  public static ProjectCommerceCatalogCommand toCommand(
      Map<String, AttributeValue> newImage
  ) {
    Objects.requireNonNull(
        newImage,
        "newImage must not be null"
    );

    // 1) Outbox 식별자 추출
    String outboxId = requireString(newImage, FIELD_ID);

    String sourceType = requireString(newImage, FIELD_SOURCE_TYPE);

    String sourceId = requireString(newImage, FIELD_SOURCE_ID);

    String eventType = requireString(newImage, FIELD_EVENT_TYPE);

    String payloadJson = requireString(newImage, FIELD_PAYLOAD);

    Instant occurredAt = requireInstant(newImage, FIELD_CREATED_AT);

    // 7) 문자열 기반 Application Command 생성
    return ProjectCommerceCatalogCommand.of(
        outboxId,
        sourceType,
        sourceId,
        eventType,
        payloadJson,
        occurredAt
    );
  }

  private static String requireString(
      Map<String, AttributeValue> image,
      String field
  ) {
    AttributeValue value = image.get(field);

    if (value == null
        || value.getS() == null
        || value.getS().isBlank()) {
      throw new IllegalArgumentException(
          field + " must not be blank"
      );
    }

    return value.getS();
  }

  private static Instant requireInstant(
      Map<String, AttributeValue> image,
      String field
  ) {
    String value = requireString(image, field);

    try {
      return Instant.parse(value);
    } catch (DateTimeException exception) {
      throw new IllegalArgumentException(
          field + " must be a valid ISO-8601 instant",
          exception
      );
    }
  }
}