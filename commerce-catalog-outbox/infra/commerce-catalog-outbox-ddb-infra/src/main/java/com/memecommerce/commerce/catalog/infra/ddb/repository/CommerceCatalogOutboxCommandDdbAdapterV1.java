package com.memecommerce.commerce.catalog.infra.ddb.repository;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogOutboxCustomException;
import com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogOutboxDdbExpressions;
import com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogOutboxDdbTokens;
import com.memecommerce.commerce.catalog.infra.ddb.mapper.CommerceCatalogOutboxItemMapper;
import com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogOutboxDdbSchema;
import com.memecommerce.commerce.catalog.infra.ddb.validator.CommerceCatalogOutboxOutboundValidator;
import com.memecommerce.commerce.catalog.outbox.domain.exception.CommerceCatalogOutboxExceptionCode;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.CreateCommerceCatalogOutboxCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class CommerceCatalogOutboxCommandDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String outboxTable;
  private final CommerceCatalogOutboxOutboundValidator validator;

  public CommerceCatalogOutboxCommandDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String outboxTable,
      CommerceCatalogOutboxOutboundValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.outboxTable = outboxTable;
    this.validator = validator;
  }

  public void createOutbox(CreateCommerceCatalogOutboxCommand command, Instant now){
    validator.validateCreate(command, now);

    PutItemRequest request = PutItemRequest.builder()
        .tableName(outboxTable)
        .item(CommerceCatalogOutboxItemMapper.toItem(command, now))
        .conditionExpression(CommerceCatalogOutboxDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .expressionAttributeNames(
            Map.of(
                CommerceCatalogOutboxDdbTokens.NAME_ID,
                CommerceCatalogOutboxDdbSchema.FIELD_ID))
        .build();

    try {
      dynamoDbClient.putItem(request);
    }catch (DynamoDbException ddbe) {
      throw new CommerceCatalogOutboxCustomException(CommerceCatalogOutboxExceptionCode.CONFLICT);
    }
  }
}
