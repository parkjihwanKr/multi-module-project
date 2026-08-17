package com.memecommerce.commerce.catalog.infra.export.repository;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.export.constants.CommerceCatalogDdbExpressions;
import com.memecommerce.commerce.catalog.infra.export.constants.CommerceCatalogDdbSchema;
import com.memecommerce.commerce.catalog.infra.export.constants.CommerceCatalogDdbTokens;
import com.memecommerce.commerce.catalog.infra.export.validator.CommerceCatalogOutboundValidator;
import java.math.BigDecimal;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;

public class CommerceCatalogDdbOutboundAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CommerceCatalogOutboundValidator validator;

  public CommerceCatalogDdbOutboundAdapterV1(DynamoDbClient dynamoDbClient, String table,
      CommerceCatalogOutboundValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  public CommerceCatalog findByTarget(String targetId, String targetType) {
    validator.validateFindByTarget(targetId, targetType);

    CommerceCatalogSourceType sourceType;
    try {
      sourceType = CommerceCatalogSourceType.fromCode(targetType);
    } catch (IllegalArgumentException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND);
    }

    try {
      Map<String, AttributeValue> item = dynamoDbClient.getItem(GetItemRequest.builder()
          .tableName(table)
          .key(Map.of(
              CommerceCatalogDdbSchema.FIELD_ID,
              AttributeValue.fromS(CommerceCatalog.idOf(sourceType, targetId))))
          .consistentRead(true)
          .projectionExpression(CommerceCatalogDdbExpressions.TARGET_SNAPSHOT_PROJECTION)
          .expressionAttributeNames(targetSnapshotAttributeNames())
          .build()).item();

      if (item == null || item.isEmpty()) {
        throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND);
      }

      CommerceCatalog catalog = toDomain(item);
      if (catalog.getStatus() != CommerceCatalogStatus.ON_SALE) {
        throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND);
      }
      return catalog;
    } catch (CommerceCatalogCustomException exception) {
      throw exception;
    } catch (DynamoDbException | IllegalArgumentException exception) {
      System.err.printf(
          "Commerce catalog target snapshot lookup failed. table=%s, targetId=%s, targetType=%s, cause=%s%n",
          table, targetId, targetType, exception.getMessage());
      exception.printStackTrace(System.err);
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  private CommerceCatalog toDomain(Map<String, AttributeValue> item) {
    return CommerceCatalog.builder()
        .id(readString(item, CommerceCatalogDdbSchema.FIELD_ID))
        .sourceId(readString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_ID))
        .sourceType(readString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE))
        .catalogType(readString(item, CommerceCatalogDdbSchema.FIELD_CATALOG_TYPE))
        .status(readString(item, CommerceCatalogDdbSchema.FIELD_STATUS))
        .catalogStatus(readString(item, CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS))
        .sourceStatus(readString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS))
        .ownerSub(readString(item, CommerceCatalogDdbSchema.FIELD_OWNER_SUB))
        .name(readString(item, CommerceCatalogDdbSchema.FIELD_NAME))
        .description(readString(item, CommerceCatalogDdbSchema.FIELD_DESCRIPTION))
        .thumbnailImageKey(readString(item, CommerceCatalogDdbSchema.FIELD_THUMBNAIL_IMAGE_KEY))
        .price(readPrice(item))
        .build();
  }

  private String readString(Map<String, AttributeValue> item, String field) {
    AttributeValue value = item.get(field);
    return value == null || Boolean.TRUE.equals(value.nul()) ? null : value.s();
  }

  private BigDecimal readPrice(Map<String, AttributeValue> item) {
    AttributeValue value = item.get(CommerceCatalogDdbSchema.FIELD_PRICE);
    return value == null || value.n() == null ? null : new BigDecimal(value.n());
  }

  private Map<String, String> targetSnapshotAttributeNames() {
    return Map.ofEntries(
        Map.entry(CommerceCatalogDdbTokens.NAME_ID, CommerceCatalogDdbSchema.FIELD_ID),
        Map.entry(CommerceCatalogDdbTokens.NAME_SOURCE_ID, CommerceCatalogDdbSchema.FIELD_SOURCE_ID),
        Map.entry(CommerceCatalogDdbTokens.NAME_SOURCE_TYPE, CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE),
        Map.entry(CommerceCatalogDdbTokens.NAME_CATALOG_TYPE, CommerceCatalogDdbSchema.FIELD_CATALOG_TYPE),
        Map.entry(CommerceCatalogDdbTokens.NAME_STATUS, CommerceCatalogDdbSchema.FIELD_STATUS),
        Map.entry(CommerceCatalogDdbTokens.NAME_CATALOG_STATUS, CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS),
        Map.entry(CommerceCatalogDdbTokens.NAME_SOURCE_STATUS, CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS),
        Map.entry(CommerceCatalogDdbTokens.NAME_OWNER_SUB, CommerceCatalogDdbSchema.FIELD_OWNER_SUB),
        Map.entry(CommerceCatalogDdbTokens.NAME_NAME, CommerceCatalogDdbSchema.FIELD_NAME),
        Map.entry(CommerceCatalogDdbTokens.NAME_DESCRIPTION, CommerceCatalogDdbSchema.FIELD_DESCRIPTION),
        Map.entry(
            CommerceCatalogDdbTokens.NAME_THUMBNAIL_KEY,
            CommerceCatalogDdbSchema.FIELD_THUMBNAIL_IMAGE_KEY),
        Map.entry(CommerceCatalogDdbTokens.NAME_PRICE, CommerceCatalogDdbSchema.FIELD_PRICE));
  }
}
