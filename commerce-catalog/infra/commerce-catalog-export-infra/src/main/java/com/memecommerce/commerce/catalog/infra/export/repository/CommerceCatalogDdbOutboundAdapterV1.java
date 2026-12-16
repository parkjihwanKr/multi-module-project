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
import com.memecommerce.platform.aws.ddb.DdbFailureClassifier;
import java.math.BigDecimal;
import java.util.Map;
import java.util.logging.Logger;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;

public class CommerceCatalogDdbOutboundAdapterV1 {
  private static final Logger LOG = Logger.getLogger(CommerceCatalogDdbOutboundAdapterV1.class.getName());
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
      sourceType = CommerceCatalogSourceType.fromCode(
          "MEME_EMOJI_REGISTRATION".equals(targetType) ? "MEME_EMOJI" : targetType);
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
      if (catalog.getId() == null || catalog.getSourceId() == null || catalog.getSourceType() == null
          || catalog.getStatus() == null || catalog.getPrice() == null || catalog.getPrice().signum() < 0
          || catalog.getOwnerSub() == null || catalog.getOwnerSub().isBlank())
        throw new IllegalArgumentException("Catalog order snapshot is incomplete");
      if (!isAvailableForOrderPreparation(catalog)) {
        throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND);
      }
      if ("MEME_EMOJI_REGISTRATION".equals(targetType)
          && catalog.getStatus() != CommerceCatalogStatus.REGISTRATION_PENDING) {
        throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND);
      }
      return catalog;
    } catch (CommerceCatalogCustomException exception) {
      throw exception;
    } catch (SdkException exception) {
      boolean retryable = DdbFailureClassifier.isRetryable(exception);
      LOG.warning("event=catalog_snapshot_lookup_failed retryable=" + retryable);
      throw new CommerceCatalogCustomException(retryable
          ? CommerceCatalogExceptionCode.DDB_OPERATION_FAILED
          : CommerceCatalogExceptionCode.DDB_PERMANENT_FAILURE, exception, retryable);
    } catch (IllegalArgumentException exception) {
      LOG.severe("event=catalog_snapshot_invalid_data");
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.INVALID_STORED_CATALOG, exception, false);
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

  private static boolean isAvailableForOrderPreparation(CommerceCatalog catalog) {
    if (catalog.getStatus() == CommerceCatalogStatus.ON_SALE) {
      return true;
    }

    // 밈모지 등록 결제는 일반 판매 결제와 달리 관리자 최종 승인 직후 진행된다.
    return catalog.getSourceType() == CommerceCatalogSourceType.MEME_EMOJI
        && catalog.getStatus() == CommerceCatalogStatus.REGISTRATION_PENDING;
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
