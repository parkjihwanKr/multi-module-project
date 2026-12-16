package com.memecommerce.product.infra.crud.mapper;

import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogOutboxFields;
import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogOutboxStatusValue;
import com.memecommerce.product.domain.exception.ProductCustomException;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;

/** commerce-catalog projection event를 원본 Product 변경과 같은 트랜잭션에 기록한다. */
public final class ProductCommerceCatalogOutboxPutMapper {

  private ProductCommerceCatalogOutboxPutMapper() {}

  public static Put buildPut(
      String tableName,
      String outboxId,
      String productId,
      String eventType,
      String payload,
      Instant now) {
    requireText("tableName", tableName);
    requireText("outboxId", outboxId);
    requireText("productId", productId);
    requireText("eventType", eventType);
    requireText("payload", payload);

    String occurredAt = now.toString();
    return Put.builder()
        .tableName(tableName)
        .item(
            Map.of(
                CommerceCatalogOutboxFields.FIELD_ID,
                AttributeValue.fromS(outboxId),
                CommerceCatalogOutboxFields.FIELD_SOURCE_TYPE,
                AttributeValue.fromS("PRODUCT"),
                CommerceCatalogOutboxFields.FIELD_SOURCE_ID,
                AttributeValue.fromS(productId),
                CommerceCatalogOutboxFields.FIELD_EVENT_TYPE,
                AttributeValue.fromS(eventType),
                CommerceCatalogOutboxFields.FIELD_PAYLOAD,
                AttributeValue.fromS(payload),
                CommerceCatalogOutboxFields.FIELD_STATUS,
                AttributeValue.fromS(CommerceCatalogOutboxStatusValue.PENDING),
                CommerceCatalogOutboxFields.FIELD_RETRY_COUNT,
                AttributeValue.fromN("0"),
                CommerceCatalogOutboxFields.FIELD_CREATED_AT,
                AttributeValue.fromS(occurredAt),
                CommerceCatalogOutboxFields.FIELD_UPDATED_AT,
                AttributeValue.fromS(occurredAt),
                CommerceCatalogOutboxFields.FIELD_AVAILABLE_AT,
                AttributeValue.fromS(occurredAt)))
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", CommerceCatalogOutboxFields.FIELD_ID))
        .build();
  }

  private static void requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw ProductCustomException.invalidArgument(fieldName + " must not be blank");
    }
  }
}
