package com.memecommerce.product.infra.mapper;

import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogEventType;
import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogOutboxFields;
import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogOutboxStatusValue;
import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogSourceType;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;

public final class CommerceCatalogOutboxPutMapper {

  private static final String NAME_ID = "#id";

  private static final String CONDITION_NOT_EXISTS_ID =
      "attribute_not_exists(#id)";

  private static final long INITIAL_RETRY_COUNT = 0L;

  private CommerceCatalogOutboxPutMapper() {
  }

  public static Put buildCreateProductOutboxPut(
      String tableName,
      String outboxId,
      String productId,
      String payload,
      Instant now
  ) {
    return buildProductOutboxPut(
        tableName,
        outboxId,
        productId,
        payload,
        CommerceCatalogEventType.CREATED,
        now
    );
  }

  public static Put buildPatchProductOutboxPut(
      String tableName,
      String outboxId,
      String productId,
      String payload,
      Instant now
  ) {
    return buildProductOutboxPut(
        tableName,
        outboxId,
        productId,
        payload,
        CommerceCatalogEventType.UPDATED,
        now
    );
  }

  private static Put buildProductOutboxPut(
      String tableName,
      String outboxId,
      String productId,
      String payload,
      CommerceCatalogEventType eventType,
      Instant now
  ) {
    // 1) Commerce Catalog Outbox 필수값 검증
    requireText("tableName", tableName);
    requireText("outboxId", outboxId);
    requireText("productId", productId);
    requireText("payload", payload);
    Objects.requireNonNull(eventType, "eventType은(는) 필수입니다.");
    Objects.requireNonNull(now, "now은(는) 필수입니다.");

    // 2) Outbox 생성 시간 설정
    String occurredAt = now.toString();

    // 3) Product Commerce Catalog Outbox 아이템 구성
    Map<String, AttributeValue> item = new HashMap<>();

    item.put(
        CommerceCatalogOutboxFields.FIELD_ID,
        stringValue(outboxId)
    );

    item.put(
        CommerceCatalogOutboxFields.FIELD_SOURCE_TYPE,
        stringValue(CommerceCatalogSourceType.PRODUCT.name())
    );

    item.put(
        CommerceCatalogOutboxFields.FIELD_SOURCE_ID,
        stringValue(productId)
    );

    item.put(
        CommerceCatalogOutboxFields.FIELD_EVENT_TYPE,
        stringValue(eventType.name())
    );

    item.put(
        CommerceCatalogOutboxFields.FIELD_PAYLOAD,
        stringValue(payload)
    );

    item.put(
        CommerceCatalogOutboxFields.FIELD_STATUS,
        stringValue(CommerceCatalogOutboxStatusValue.PENDING)
    );

    item.put(
        CommerceCatalogOutboxFields.FIELD_RETRY_COUNT,
        numberValue(INITIAL_RETRY_COUNT)
    );

    item.put(
        CommerceCatalogOutboxFields.FIELD_CREATED_AT,
        stringValue(occurredAt)
    );

    item.put(
        CommerceCatalogOutboxFields.FIELD_UPDATED_AT,
        stringValue(occurredAt)
    );

    item.put(
        CommerceCatalogOutboxFields.FIELD_AVAILABLE_AT,
        stringValue(occurredAt)
    );

    // 4) 동일한 Outbox ID의 중복 생성을 방지하는 Put 요청 생성
    return Put.builder()
        .tableName(tableName)
        .item(item)
        .conditionExpression(CONDITION_NOT_EXISTS_ID)
        .expressionAttributeNames(
            Map.of(
                NAME_ID,
                CommerceCatalogOutboxFields.FIELD_ID
            )
        )
        .build();
  }

  private static AttributeValue stringValue(String value) {
    return AttributeValue.builder()
        .s(value)
        .build();
  }

  private static AttributeValue numberValue(long value) {
    return AttributeValue.builder()
        .n(Long.toString(value))
        .build();
  }

  private static void requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(
          fieldName + "은(는) 필수입니다."
      );
    }
  }
}