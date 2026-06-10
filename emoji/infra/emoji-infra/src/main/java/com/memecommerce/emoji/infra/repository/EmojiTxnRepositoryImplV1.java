package com.memecommerce.emoji.infra.repository;

import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.mapper.CreateEmojiItemMapper;
import com.memecommerce.emoji.infra.mapper.EmojiCatalogOutboxPutMapper;
import com.memecommerce.emoji.infra.validator.EmojiValidator;
import com.memecommerce.emoji.port.repository.EmojiTxnRepositoryV1;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;

public class EmojiTxnRepositoryImplV1 implements EmojiTxnRepositoryV1 {

  private final String emojiTable;
  private final String commerceCatalogOutboxTable;
  private final DynamoDbClient dynamoDbClient;
  private final EmojiValidator emojiValidator;

  public EmojiTxnRepositoryImplV1(
      String emojiTable,
      String commerceCatalogOutboxTable,
      DynamoDbClient dynamoDbClient,
      EmojiValidator emojiValidator
  ) {
    this.emojiTable = EmojiRepositorySupport.requireTable(emojiTable);
    this.commerceCatalogOutboxTable =
        EmojiRepositorySupport.requireTable(commerceCatalogOutboxTable);
    this.dynamoDbClient =
        EmojiRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.emojiValidator = Objects.requireNonNull(
        emojiValidator,
        "emojiValidator must not be null"
    );
  }

  @Override
  public void create(EmojiPack emojiPack, String catalogPayload, Instant now) {
    // 1) 생성 요청과 생성 시각 검증
    emojiValidator.validateCreate(emojiPack);
    Objects.requireNonNull(now, "now must not be null");
    requireText("catalogPayload", catalogPayload);

    // 2) EmojiPack 저장 item 생성
    Map<String, AttributeValue> emojiItem =
        CreateEmojiItemMapper.toItem(emojiPack);

    // 3) EmojiPack 생성 Put 요청 구성
    Put emojiPut =
        Put.builder()
            .tableName(emojiTable)
            .item(emojiItem)
            .conditionExpression(CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
            .build();

    // 4) Commerce Catalog Outbox 생성 Put 요청 구성
    Put outboxPut =
        EmojiCatalogOutboxPutMapper.buildCreateEmojiOutboxPut(
            commerceCatalogOutboxTable,
            UUID.randomUUID().toString(),
            emojiPack.getId(),
            catalogPayload,
            now);

    try {
      // 5) EmojiPack과 Commerce Catalog Outbox를 하나의 트랜잭션으로 저장
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .put(emojiPut)
                      .build(),
                  TransactWriteItem.builder()
                      .put(outboxPut)
                      .build()
              )
              .build()
      );
    } catch (TransactionCanceledException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (RuntimeException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  private static void requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
  }
}
