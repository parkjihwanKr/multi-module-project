package com.memecommerce.commerce.catalog.infra.consumer.event.repository;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.consumer.event.mapper.CommerceCatalogDdbItemMapper;
import com.memecommerce.commerce.catalog.infra.consumer.event.validator.CommerceCatalogConsumerEventDdbValidator;
import com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions;
import com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema;
import com.memecommerce.commerce.catalog.infra.ddb.support.CommerceCatalogRepositorySupport;
import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogOutboxFields;
import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogOutboxStatusValue;
import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.CommerceCatalogCommand;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class CommerceCatalogConsumerEventDdbAdapterV1 {
  private final String table;
  private final String outboxTable;
  private final DynamoDbClient dynamoDbClient;
  private final CommerceCatalogConsumerEventDdbValidator validator;

  public CommerceCatalogConsumerEventDdbAdapterV1(
      String table,
      String outboxTable,
      DynamoDbClient dynamoDbClient,
      CommerceCatalogConsumerEventDdbValidator validator) {
    this.table = table;
    this.outboxTable = outboxTable;
    this.dynamoDbClient = dynamoDbClient;
    this.validator = validator;
  }

  public void create(CommerceCatalogCommand command) {
    validator.requireCommand(command);

    try {
      dynamoDbClient.putItem(
          PutItemRequest.builder()
              .tableName(table)
              .item(CommerceCatalogDdbItemMapper.toCreateItem(command))
              .conditionExpression(CommerceCatalogDdbExpressions.conditionAttributeNotExistsId())
              .expressionAttributeNames(names(CommerceCatalogDdbSchema.FIELD_ID))
              .build());
    } catch (ConditionalCheckFailedException exception) {
      if (isAlreadyProjected(command)) {
        return;
      }
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.ALREADY_EXISTS);
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  public void patchStockStatus(
      String productId, String status, long productVersion, Instant occurredAt) {
    if (!java.util.Set.of("ON_SALE", "TEMPORARILY_SOLD_OUT", "SOLD_OUT", "SALE_ENDED")
            .contains(status)
        || productVersion <= 0) throw new IllegalArgumentException("상품 재고 상태 이벤트가 올바르지 않습니다.");
    // 임시 품절은 ON_SALE 목록 인덱스에 남겨 목록과 상세에서 계속 조회한다.
    String indexStatus = "TEMPORARILY_SOLD_OUT".equals(status) ? "ON_SALE" : status;
    Map<String, AttributeValue> key = CommerceCatalogRepositorySupport.pk("PRODUCT#" + productId);
    try {
      dynamoDbClient.updateItem(
          UpdateItemRequest.builder()
              .tableName(table)
              .key(key)
              .conditionExpression(
                  "attribute_exists(id) AND sourceType = :source AND"
                      + " (attribute_not_exists(stockProductVersion) OR stockProductVersion < :pv)"
                      + " AND (attribute_not_exists(updatedAt) OR updatedAt <= :at) AND #st IN"
                      + " (:sale, :temporary, :sold)")
              .updateExpression(
                  "SET #st = :status, catalogStatus = :index, sourceStatus = :index, "
                      + "updatedAt = :at, stockProductVersion = :pv ADD ver :one")
              .expressionAttributeNames(Map.of("#st", "status"))
              .expressionAttributeValues(
                  Map.of(
                      ":source",
                      AttributeValue.fromS("PRODUCT"),
                      ":pv",
                      AttributeValue.fromN(Long.toString(productVersion)),
                      ":at",
                      AttributeValue.fromN(Long.toString(occurredAt.toEpochMilli())),
                      ":status",
                      AttributeValue.fromS(status),
                      ":index",
                      AttributeValue.fromS("PRODUCT#" + indexStatus),
                      ":sale",
                      AttributeValue.fromS("ON_SALE"),
                      ":temporary",
                      AttributeValue.fromS("TEMPORARILY_SOLD_OUT"),
                      ":sold",
                      AttributeValue.fromS("SOLD_OUT"),
                      ":one",
                      AttributeValue.fromN("1")))
              .build());
    } catch (ConditionalCheckFailedException exception) {
      var current =
          dynamoDbClient
              .getItem(
                  GetItemRequest.builder().tableName(table).key(key).consistentRead(true).build())
              .item();
      if (current.isEmpty())
        throw new IllegalStateException("상품 카탈로그 생성 이벤트를 먼저 처리해야 합니다.", exception);
      // 중복·역순 전달 또는 판매 종료/검수/삭제 상태는 재고 이벤트로 덮어쓰지 않는다.
      var currentStatus = current.get("status");
      var currentVersion = current.get("stockProductVersion");
      var updated = current.get("updatedAt");
      if (currentVersion != null && Long.parseLong(currentVersion.n()) >= productVersion) return;
      if (updated != null && Long.parseLong(updated.n()) > occurredAt.toEpochMilli()) return;
      if (currentStatus != null
          && java.util.Set.of("SALE_ENDED", "DELETED", "REJECTED", "POLICY_VIOLATION").contains(currentStatus.s()))
        return;
      throw new IllegalStateException("상품 카탈로그 판매 상태 반영 후 재고 이벤트를 재시도해야 합니다.", exception);
    }
  }

  public void update(CommerceCatalogCommand command) {
    validator.requireCommand(command);

    try {
      dynamoDbClient.updateItem(
          UpdateItemRequest.builder()
              .tableName(table)
              .key(
                  CommerceCatalogRepositorySupport.pk(
                      CommerceCatalogDdbItemMapper.catalogId(command)))
              .conditionExpression(CommerceCatalogDdbExpressions.conditionExistsSourceAndNotStale())
              .updateExpression(CommerceCatalogDdbExpressions.updatePatchCatalogFields())
              .expressionAttributeNames(
                  names(
                      CommerceCatalogDdbSchema.FIELD_ID,
                      CommerceCatalogDdbSchema.FIELD_SOURCE_ID,
                      CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE,
                      CommerceCatalogDdbSchema.FIELD_CATALOG_TYPE,
                      CommerceCatalogDdbSchema.FIELD_STATUS,
                      CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS,
                      CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS,
                      CommerceCatalogDdbSchema.FIELD_OWNER_SUB,
                      CommerceCatalogDdbSchema.FIELD_OWNER_NICKNAME,
                      CommerceCatalogDdbSchema.FIELD_IMAGE_KEY_LIST,
                      CommerceCatalogDdbSchema.FIELD_NAME,
                      CommerceCatalogDdbSchema.FIELD_SEARCH_NAME_KEY,
                      CommerceCatalogDdbSchema.FIELD_DESCRIPTION,
                      CommerceCatalogDdbSchema.FIELD_CATEGORY,
                      CommerceCatalogDdbSchema.FIELD_COLOR,
                      CommerceCatalogDdbSchema.FIELD_SIZE,
                      CommerceCatalogDdbSchema.FIELD_CERTIFICATES_TO_STRING,
                      CommerceCatalogDdbSchema.FIELD_CERT_VISIBILITY,
                      CommerceCatalogDdbSchema.FIELD_THUMBNAIL_IMAGE_KEY,
                      CommerceCatalogDdbSchema.FIELD_PRICE,
                      CommerceCatalogDdbSchema.FIELD_TAGS,
                      CommerceCatalogDdbSchema.FIELD_SEARCHABLE,
                      CommerceCatalogDdbSchema.FIELD_UPDATED_AT,
                      CommerceCatalogDdbSchema.FIELD_SALE_START_AT,
                      CommerceCatalogDdbSchema.FIELD_SALE_END_AT,
                      CommerceCatalogDdbSchema.FIELD_VER))
              .expressionAttributeValues(CommerceCatalogDdbItemMapper.toPatchValues(command))
              .build());
    } catch (ConditionalCheckFailedException exception) {
      if (isStaleProjection(command)) {
        return;
      }
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND);
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  public boolean approve(CommerceCatalogCommand command) {
    validator.requireCommand(command);

    try {
      // 승인 이벤트가 CommerceCatalog의 최초 projection이다.
      dynamoDbClient.putItem(
          PutItemRequest.builder()
              .tableName(table)
              .item(CommerceCatalogDdbItemMapper.toCreateItem(command))
              .conditionExpression(CommerceCatalogDdbExpressions.conditionAttributeNotExistsId())
              .expressionAttributeNames(names(CommerceCatalogDdbSchema.FIELD_ID))
              .build());
      return true;
    } catch (ConditionalCheckFailedException exception) {
      // CREATED projection으로 이미 존재하는 row는 새 승인 상태로 갱신해야 한다.
      // 기존 구현은 같은 source면 성공으로 간주해 REVIEW_PENDING row를 그대로 남겼다.
      if (isSameSource(getCurrentItem(command), command)) {
        return updateStatus(command);
      }
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.ALREADY_EXISTS);
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  public void reject(CommerceCatalogCommand command) {
    updateStatus(command);
  }

  public void delete(CommerceCatalogCommand command) {
    updateStatus(command);
  }

  public void restore(CommerceCatalogCommand command) {
    updateStatus(command);
  }

  public void markOutboxProcessed(String outboxId, Instant processedAt) {
    if (outboxId == null || outboxId.isBlank()) {
      throw new IllegalArgumentException("outboxId must not be blank");
    }
    if (processedAt == null) {
      throw new IllegalArgumentException("processedAt must not be null");
    }

    try {
      dynamoDbClient.updateItem(
          UpdateItemRequest.builder()
              .tableName(outboxTable)
              .key(Map.of(CommerceCatalogOutboxFields.FIELD_ID, AttributeValue.fromS(outboxId)))
              .conditionExpression("attribute_exists(#id)")
              .updateExpression("SET #status = :processed, #updatedAt = :updatedAt")
              .expressionAttributeNames(
                  Map.of(
                      "#id", CommerceCatalogOutboxFields.FIELD_ID,
                      "#status", CommerceCatalogOutboxFields.FIELD_STATUS,
                      "#updatedAt", CommerceCatalogOutboxFields.FIELD_UPDATED_AT))
              .expressionAttributeValues(
                  Map.of(
                      ":processed",
                          AttributeValue.fromS(CommerceCatalogOutboxStatusValue.PROCESSED),
                      ":updatedAt", AttributeValue.fromS(processedAt.toString())))
              .build());
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  private boolean updateStatus(CommerceCatalogCommand command) {
    validator.requireCommand(command);

    try {
      dynamoDbClient.updateItem(
          UpdateItemRequest.builder()
              .tableName(table)
              .key(
                  CommerceCatalogRepositorySupport.pk(
                      CommerceCatalogDdbItemMapper.catalogId(command)))
              .conditionExpression(CommerceCatalogDdbExpressions.conditionExistsSourceAndNotStale())
              .updateExpression(CommerceCatalogDdbExpressions.updateSetStatusFields())
              .expressionAttributeNames(
                  names(
                      CommerceCatalogDdbSchema.FIELD_ID,
                      CommerceCatalogDdbSchema.FIELD_SOURCE_ID,
                      CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE,
                      CommerceCatalogDdbSchema.FIELD_STATUS,
                      CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS,
                      CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS,
                      CommerceCatalogDdbSchema.FIELD_SEARCHABLE,
                      CommerceCatalogDdbSchema.FIELD_UPDATED_AT,
                      CommerceCatalogDdbSchema.FIELD_VER))
              .expressionAttributeValues(CommerceCatalogDdbItemMapper.toStatusValues(command))
              .build());
      return true;
    } catch (ConditionalCheckFailedException exception) {
      if (isStaleProjection(command)) {
        return false;
      }
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND);
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  private static Map<String, String> names(String... fields) {
    Map<String, String> names = new LinkedHashMap<>();

    for (String field : fields) {
      names.put(CommerceCatalogDdbExpressions.nameOfCatalogField(field), field);
    }

    return names;
  }

  private boolean isAlreadyProjected(CommerceCatalogCommand command) {
    Map<String, AttributeValue> item = getCurrentItem(command);
    if (item.isEmpty()) {
      return false;
    }

    return isSameSource(item, command)
        && ("POLICY_VIOLATION".equals(readString(item, CommerceCatalogDdbSchema.FIELD_STATUS))
            || !isIncomingNewer(item, command));
  }

  private boolean isStaleProjection(CommerceCatalogCommand command) {
    Map<String, AttributeValue> item = getCurrentItem(command);
    if (item.isEmpty() || !isSameSource(item, command)) {
      return false;
    }

    return "POLICY_VIOLATION".equals(readString(item, CommerceCatalogDdbSchema.FIELD_STATUS))
        || !isIncomingNewer(item, command);
  }

  private Map<String, AttributeValue> getCurrentItem(CommerceCatalogCommand command) {
    try {
      GetItemResponse response =
          dynamoDbClient.getItem(
              GetItemRequest.builder()
                  .tableName(table)
                  .key(
                      CommerceCatalogRepositorySupport.pk(
                          CommerceCatalogDdbItemMapper.catalogId(command)))
                  .consistentRead(true)
                  .build());

      return response.hasItem() ? response.item() : Map.of();
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  private boolean isSameSource(Map<String, AttributeValue> item, CommerceCatalogCommand command) {
    return command.getId().equals(readString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_ID))
        && command
            .getSourceType()
            .equals(readString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE));
  }

  private boolean isIncomingNewer(
      Map<String, AttributeValue> item, CommerceCatalogCommand command) {
    Long currentUpdatedAt = readLong(item, CommerceCatalogDdbSchema.FIELD_UPDATED_AT);
    Long incomingUpdatedAt = parseEpochMillis(command.getProjectedAt());
    return currentUpdatedAt == null || incomingUpdatedAt > currentUpdatedAt;
  }

  private static String readString(Map<String, AttributeValue> item, String field) {
    AttributeValue value = item.get(field);
    if (value == null || value.s() == null || value.s().isBlank()) {
      return null;
    }
    return value.s();
  }

  private static Long readLong(Map<String, AttributeValue> item, String field) {
    AttributeValue value = item.get(field);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return null;
    }
    return Long.valueOf(value.n());
  }

  private static Long parseEpochMillis(String instant) {
    return Instant.parse(instant).toEpochMilli();
  }
}
