package com.memecommerce.product.infra.export.mapper;

import com.memecommerce.common.types.ProductInventoryKey;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.entity.ProductSummary;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import com.memecommerce.product.port.export.usecase.command.CreateProductDraftCommand;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.Update;

/** export-infra 전용 상품 초안 생성 트랜잭션 DDB 요청 mapper. */
public final class ProductDraftCreateDdbMapper {

  private static final String CATALOG_FIELD_ID = "id";
  private static final String CATALOG_FIELD_SOURCE_TYPE = "sourceType";
  private static final String CATALOG_FIELD_SOURCE_ID = "sourceId";
  private static final String CATALOG_FIELD_EVENT_TYPE = "eventType";
  private static final String CATALOG_FIELD_PAYLOAD = "payload";
  private static final String CATALOG_FIELD_STATUS = "status";
  private static final String CATALOG_FIELD_RETRY_COUNT = "retryCount";
  private static final String CATALOG_FIELD_CREATED_AT = "createdAt";
  private static final String CATALOG_FIELD_UPDATED_AT = "updatedAt";
  private static final String CATALOG_FIELD_AVAILABLE_AT = "availableAt";

  private ProductDraftCreateDdbMapper() {}

  public static Put productPut(String tableName, CreateProductDraftCommand command, Instant now) {
    ProductStatus status = ProductStatus.REVIEW_PENDING;
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(ProductDdbSchema.FIELD_ID, string(command.getId()));
    if (command.getSourceOutboxId() != null) {
      item.put("sourceOutboxId", string(command.getSourceOutboxId()));
      item.put("draftCatalogOutboxId", string(command.getCommerceCatalogOutboxId()));
    }
    item.put(
        ProductDdbSchema.FIELD_INVENTORY_IDS,
        stringList(
            command.getVariants().stream()
                .map(
                    variant ->
                        ProductInventoryKey.of(
                            command.getId(), variant.getColor(), variant.getSize()))
                .toList()));
    item.put(ProductDdbSchema.FIELD_USER_SUB, string(command.getUserSub()));
    item.put(ProductDdbSchema.FIELD_OWNER_NICKNAME, string(command.getOwnerNickname()));
    item.put(ProductDdbSchema.FIELD_NAME, string(command.getName()));
    item.put(ProductDdbSchema.FIELD_DESCRIPTION, nullableString(command.getDescription()));
    item.put(
        ProductDdbSchema.FIELD_PRICE, AttributeValue.fromN(command.getPrice().toPlainString()));
    item.put(ProductDdbSchema.FIELD_CATEGORIES, nullableString(command.getCategory()));
    item.put(ProductDdbSchema.FIELD_COLOR, stringList(command.getColor()));
    item.put(ProductDdbSchema.FIELD_SIZE, stringList(command.getSize()));
    item.put(ProductDdbSchema.FIELD_TAGS, stringList(command.getTags()));
    item.put(ProductDdbSchema.FIELD_SEARCHABLE, AttributeValue.fromBool(command.isSearchable()));
    item.put(
        ProductDdbSchema.FIELD_SEARCH_BOOST_SCORE, nullableNumber(command.getSearchBoostScore()));
    item.put(ProductDdbSchema.FIELD_STATUS, string(status.getCode()));
    item.put(
        ProductDdbSchema.FIELD_STATUS_CREATED_AT,
        string(status.getCode() + "#" + now.toEpochMilli()));
    item.put(
        ProductDdbSchema.FIELD_CERT_VISIBILITY,
        AttributeValue.fromBool(command.isCertificateVisible()));
    item.put(ProductDdbSchema.FIELD_CREATED_AT, epochMillis(now));
    item.put(ProductDdbSchema.FIELD_UPDATED_AT, epochMillis(now));
    item.put(ProductDdbSchema.FIELD_COVER_IMAGE_KEY, nullableString(command.getCoverImageKey()));
    item.put(
        ProductDdbSchema.FIELD_THUMBNAIL_PRODUCT_IMAGE_KEY,
        nullableString(command.getThumbnailProductImageKey()));
    item.put(ProductDdbSchema.FIELD_IMAGE_KEY_LIST, stringList(command.getImageKeyList()));
    item.put(
        ProductDdbSchema.FIELD_CERTIFICATE_KEY_LIST, stringList(command.getCertificateKeyList()));
    item.put(ProductDdbSchema.FIELD_PREVIOUS_STATUS, AttributeValue.builder().nul(true).build());
    item.put(ProductDdbSchema.FIELD_VER, AttributeValue.fromN("1"));
    item.put(ProductDdbSchema.FIELD_SALE_START_AT, epochMillis(command.getSaleStartAt()));
    item.put(ProductDdbSchema.FIELD_SALE_END_AT, epochMillis(command.getSaleEndAt()));

    return Put.builder()
        .tableName(tableName)
        .item(item)
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", ProductDdbSchema.FIELD_ID))
        .build();
  }

  public static Put uniqueNamePut(
      String tableName, CreateProductDraftCommand command, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(
        ProductDdbSchema.FIELD_ID,
        string(ProductDdbSchema.UNIQUE_PRODUCT_NAME_PREFIX + normalizeName(command.getName())));
    item.put(ProductDdbSchema.FIELD_PRODUCT_ID, string(command.getId()));
    item.put(ProductDdbSchema.FIELD_NAME, string(command.getName()));
    item.put(ProductDdbSchema.FIELD_CREATED_AT, epochMillis(now));

    return Put.builder()
        .tableName(tableName)
        .item(item)
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", ProductDdbSchema.FIELD_ID))
        .build();
  }

  public static Update productSummaryUpdate(
      String tableName, CreateProductDraftCommand command, Instant now) {
    return Update.builder()
        .tableName(tableName)
        .key(Map.of(ProductDdbSchema.FIELD_ID, string(ProductSummary.idOf(command.getUserSub()))))
        .updateExpression(
            "SET #userSub = if_not_exists(#userSub, :userSub), "
                + "#createdAt = if_not_exists(#createdAt, :createdAt), #updatedAt = :updatedAt "
                + "ADD #totalCount :one, #reviewPendingCount :one")
        .expressionAttributeNames(
            Map.of(
                "#userSub", ProductDdbSchema.FIELD_USER_SUB,
                "#createdAt", ProductDdbSchema.FIELD_CREATED_AT,
                "#updatedAt", ProductDdbSchema.FIELD_UPDATED_AT,
                "#totalCount", ProductDdbSchema.FIELD_TOTAL_COUNT,
                "#reviewPendingCount", ProductDdbSchema.FIELD_REVIEW_PENDING_COUNT))
        .expressionAttributeValues(
            Map.of(
                ":userSub", string(command.getUserSub()),
                ":createdAt", epochMillis(now),
                ":updatedAt", epochMillis(now),
                ":one", AttributeValue.fromN("1")))
        .build();
  }

  public static Put commerceCatalogOutboxPut(
      String tableName, CreateProductDraftCommand command, Instant now) {
    String occurredAt = now.toString();
    return Put.builder()
        .tableName(tableName)
        .item(
            Map.of(
                CATALOG_FIELD_ID, string(command.getCommerceCatalogOutboxId()),
                CATALOG_FIELD_SOURCE_TYPE, string("PRODUCT"),
                CATALOG_FIELD_SOURCE_ID, string(command.getId()),
                CATALOG_FIELD_EVENT_TYPE, string(command.getCommerceCatalogEventType()),
                CATALOG_FIELD_PAYLOAD, string(command.getCommerceCatalogPayloadJson()),
                CATALOG_FIELD_STATUS, string("PENDING"),
                CATALOG_FIELD_RETRY_COUNT, AttributeValue.fromN("0"),
                CATALOG_FIELD_CREATED_AT, string(occurredAt),
                CATALOG_FIELD_UPDATED_AT, string(occurredAt),
                CATALOG_FIELD_AVAILABLE_AT, string(occurredAt)))
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", CATALOG_FIELD_ID))
        .build();
  }

  private static AttributeValue string(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue number(Long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  private static AttributeValue epochMillis(Instant value) {
    return AttributeValue.fromN(Long.toString(value.toEpochMilli()));
  }

  private static AttributeValue nullableString(String value) {
    return value == null || value.isBlank()
        ? AttributeValue.builder().nul(true).build()
        : string(value);
  }

  private static AttributeValue nullableNumber(Long value) {
    return value == null ? AttributeValue.builder().nul(true).build() : number(value);
  }

  private static AttributeValue stringList(List<String> values) {
    List<AttributeValue> items = new ArrayList<>();
    if (values != null) {
      for (String value : values) {
        if (value != null && !value.isBlank()) {
          items.add(string(value));
        }
      }
    }
    return AttributeValue.fromL(items);
  }

  private static String normalizeName(String name) {
    return name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
  }
}
