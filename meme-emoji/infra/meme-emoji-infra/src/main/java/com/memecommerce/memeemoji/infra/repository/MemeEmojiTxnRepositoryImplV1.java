package com.memecommerce.memeemoji.infra.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbExpressions;
import com.memecommerce.memeemoji.infra.mapper.CreateMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiCatalogOutboxPutMapper;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.port.repository.MemeEmojiTxnRepositoryV1;
import java.util.UUID;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class MemeEmojiTxnRepositoryImplV1 implements MemeEmojiTxnRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String memeEmojiTable;
  private final String commerceCatalogOutboxTable;
  private final MemeEmojiValidator validator;

  public MemeEmojiTxnRepositoryImplV1(
      DynamoDbClient dynamoDbClient,
      String memeEmojiTable,
      String commerceCatalogOutboxTable,
      MemeEmojiValidator validator
  ) {
    this.dynamoDbClient = MemeEmojiRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.memeEmojiTable = MemeEmojiRepositorySupport.requireTable(memeEmojiTable);
    this.commerceCatalogOutboxTable =
        MemeEmojiRepositorySupport.requireTable(commerceCatalogOutboxTable);
    this.validator = MemeEmojiRepositorySupport.requireMemeEmojiValidator(validator);
  }

  @Override
  public void createDraft(MemeEmojiPack memeEmojiPack, String catalogPayloadToJson) {
    validator.validateCreate(memeEmojiPack, catalogPayloadToJson);
    requireText("catalogPayloadToJson", catalogPayloadToJson);

    Put memeEmojiPut = Put.builder()
        .tableName(memeEmojiTable)
        .item(CreateMemeEmojiItemMapper.toItem(memeEmojiPack))
        .conditionExpression(MemeEmojiDdbExpressions.conditionCreateDraft())
        .expressionAttributeNames(MemeEmojiDdbExpressions.namesForCreateDraft())
        .build();
    Put outboxPut = MemeEmojiCatalogOutboxPutMapper.buildCreateMemeEmojiOutboxPut(
        commerceCatalogOutboxTable,
        generateId(),
        memeEmojiPack.getId(),
        catalogPayloadToJson,
        memeEmojiPack.getCreatedAt());

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().put(memeEmojiPut).build(),
                  TransactWriteItem.builder().put(outboxPut).build())
              .build());
    } catch (TransactionCanceledException tce) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    } catch (RuntimeException re) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    }
  }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }

  private String generateId() {
    return UUID.randomUUID().toString();
  }
}
