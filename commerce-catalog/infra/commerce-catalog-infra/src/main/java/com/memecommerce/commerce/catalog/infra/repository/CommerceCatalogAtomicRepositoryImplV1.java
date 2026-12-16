package com.memecommerce.commerce.catalog.infra.repository;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions;
import com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema;
import com.memecommerce.commerce.catalog.infra.ddb.support.CommerceCatalogRepositorySupport;
import com.memecommerce.commerce.catalog.infra.mapper.CommerceCatalogItemMapper;
import com.memecommerce.commerce.catalog.infra.validator.CommerceCatalogValidator;
import com.memecommerce.commerce.catalog.port.repository.CommerceCatalogAtomicRepositoryV1;
import com.memecommerce.commerce.catalog.port.usecase.command.CommerceCatalogCommand;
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

public class CommerceCatalogAtomicRepositoryImplV1 implements
    CommerceCatalogAtomicRepositoryV1 {

  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final CommerceCatalogValidator validator;

  public CommerceCatalogAtomicRepositoryImplV1(
      String table,
      DynamoDbClient dynamoDbClient,
      CommerceCatalogValidator validator
  ) {
    this.table = CommerceCatalogRepositorySupport.requireTable(table);
    this.dynamoDbClient =
        CommerceCatalogRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.validator = requireValidator(validator);
  }

  @Override
  public void create(CommerceCatalogCommand command) {
    validator.requireCommand(command);

    try {
      dynamoDbClient.putItem(
          PutItemRequest.builder()
              .tableName(table)
              .item(CommerceCatalogItemMapper.toCreateItem(command))
              .conditionExpression(CommerceCatalogDdbExpressions.conditionAttributeNotExistsId())
              .expressionAttributeNames(names(CommerceCatalogDdbSchema.FIELD_ID))
              .build());
    } catch (ConditionalCheckFailedException exception) {
      if (isAlreadyProjected(command)) {
        return;
      }
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.ALREADY_EXISTS
      );
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.DDB_OPERATION_FAILED
      );
    }
  }

  @Override
  public void update(CommerceCatalogCommand command) {
    validator.requireCommand(command);

    try {
      dynamoDbClient.updateItem(
          UpdateItemRequest.builder()
              .tableName(table)
              .key(CommerceCatalogRepositorySupport.pk(CommerceCatalogItemMapper.catalogId(command)))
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
                      CommerceCatalogDdbSchema.FIELD_OWNER_EMOJI_ITEM_KEY,
                      CommerceCatalogDdbSchema.FIELD_NAME,
                      CommerceCatalogDdbSchema.FIELD_DESCRIPTION,
                      CommerceCatalogDdbSchema.FIELD_THUMBNAIL_IMAGE_KEY,
                      CommerceCatalogDdbSchema.FIELD_PRICE,
                      CommerceCatalogDdbSchema.FIELD_TAGS,
                      CommerceCatalogDdbSchema.FIELD_SEARCHABLE,
                      CommerceCatalogDdbSchema.FIELD_UPDATED_AT,
                      CommerceCatalogDdbSchema.FIELD_VER
                  )
              )
              .expressionAttributeValues(CommerceCatalogItemMapper.toPatchValues(command))
              .build()
      );
    } catch (ConditionalCheckFailedException exception) {
      if (isStaleProjection(command)) {
        return;
      }
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND);
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  @Override
  public void approve(CommerceCatalogCommand command) {
    updateStatus(command);
  }

  @Override
  public void reject(CommerceCatalogCommand command) {
    updateStatus(command);
  }

  @Override
  public void delete(CommerceCatalogCommand command) {
    updateStatus(command);
  }

  @Override
  public void restore(CommerceCatalogCommand command) {
    updateStatus(command);
  }

  private void updateStatus(CommerceCatalogCommand command) {
    validator.requireCommand(command);

    try {
      dynamoDbClient.updateItem(
          UpdateItemRequest.builder()
              .tableName(table)
              .key(CommerceCatalogRepositorySupport.pk(CommerceCatalogItemMapper.catalogId(command)))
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
                      CommerceCatalogDdbSchema.FIELD_OWNER_EMOJI_ITEM_KEY,
                      CommerceCatalogDdbSchema.FIELD_SEARCHABLE,
                      CommerceCatalogDdbSchema.FIELD_UPDATED_AT,
                      CommerceCatalogDdbSchema.FIELD_VER
                  )
              )
              .expressionAttributeValues(CommerceCatalogItemMapper.toStatusValues(command))
              .build()
      );
    } catch (ConditionalCheckFailedException exception) {
      if (isStaleProjection(command)) {
        return;
      }
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND);
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  private static Map<String, String> names(String... fields) {
    Map<String, String> names = new LinkedHashMap<>();

    for (String field : fields) {
      names.put(
          CommerceCatalogDdbExpressions.nameOfCatalogField(field),
          field
      );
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
                  .key(CommerceCatalogRepositorySupport.pk(CommerceCatalogItemMapper.catalogId(command)))
                  .consistentRead(true)
                  .build());

      return response.hasItem() ? response.item() : Map.of();
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  private boolean isSameSource(Map<String, AttributeValue> item, CommerceCatalogCommand command) {
    return command.getId().equals(readString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_ID))
        && command.getSourceType().equals(readString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE));
  }

  private boolean isIncomingNewer(Map<String, AttributeValue> item, CommerceCatalogCommand command) {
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
    return java.time.Instant.parse(instant).toEpochMilli();
  }

  private static CommerceCatalogValidator requireValidator(CommerceCatalogValidator validator) {
    if (validator == null) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_COMMAND);}

    return validator;
  }
}
