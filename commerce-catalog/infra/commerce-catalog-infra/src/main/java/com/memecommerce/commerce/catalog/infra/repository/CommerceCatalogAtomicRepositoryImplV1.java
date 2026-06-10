package com.memecommerce.commerce.catalog.infra.repository;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.constants.CommerceCatalogDdbExpressions;
import com.memecommerce.commerce.catalog.infra.constants.CommerceCatalogDdbSchema;
import com.memecommerce.commerce.catalog.infra.mapper.CommerceCatalogItemMapper;
import com.memecommerce.commerce.catalog.infra.validator.CommerceCatalogValidator;
import com.memecommerce.commerce.catalog.port.repository.CommerceCatalogAtomicRepositoryV1;
import com.memecommerce.commerce.catalog.port.usecase.command.CommerceCatalogCommand;
import java.util.LinkedHashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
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
              .conditionExpression(CommerceCatalogDdbExpressions.conditionExistsIdAndMatchSource())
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
                      CommerceCatalogDdbSchema.FIELD_THUMBNAIL_KEY,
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
              .conditionExpression(CommerceCatalogDdbExpressions.conditionExistsIdAndMatchSource())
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

  private static CommerceCatalogValidator requireValidator(CommerceCatalogValidator validator) {
    if (validator == null) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_COMMAND);}

    return validator;
  }
}