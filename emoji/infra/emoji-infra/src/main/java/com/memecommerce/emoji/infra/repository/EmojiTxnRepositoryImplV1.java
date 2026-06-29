package com.memecommerce.emoji.infra.repository;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.constants.EmojiDdbExpressions;
import com.memecommerce.emoji.infra.constants.EmojiDdbSchema;
import com.memecommerce.emoji.infra.mapper.EmojiCatalogOutboxPutMapper;
import com.memecommerce.emoji.infra.mapper.EmojiItemMapper;
import com.memecommerce.emoji.infra.mapper.EmojiTxnRequestMapper;
import com.memecommerce.emoji.infra.validator.EmojiValidator;
import com.memecommerce.emoji.port.repository.EmojiTxnRepositoryV1;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.command.RefundEmojiCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.SoftDeleteEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.result.ApproveEmojiTxnResult;
import com.memecommerce.emoji.port.usecase.result.PatchEmojiPackTxnResult;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class EmojiTxnRepositoryImplV1 implements EmojiTxnRepositoryV1 {

  private final String emojiTable;
  private final String commerceCatalogOutboxTable;
  private final DynamoDbClient dynamoDbClient;
  private final EmojiValidator validator;

  public EmojiTxnRepositoryImplV1(
      String emojiTable,
      String commerceCatalogOutboxTable,
      DynamoDbClient dynamoDbClient,
      EmojiValidator validator
  ) {
    this.emojiTable = EmojiRepositorySupport.requireTable(emojiTable);
    this.commerceCatalogOutboxTable =
        EmojiRepositorySupport.requireTable(commerceCatalogOutboxTable);
    this.dynamoDbClient =
        EmojiRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.validator = Objects.requireNonNull(validator, "validator must not be null");
  }

  @Override
  public void create(EmojiPack emojiPack, String catalogPayload, Instant now) {
    validator.validateCreate(emojiPack, catalogPayload, now);

    transactWrite(
        TransactWriteItem.builder()
            .put(EmojiTxnRequestMapper.buildCreateEmojiPut(emojiTable, emojiPack))
            .build(),
        TransactWriteItem.builder()
            .put(EmojiCatalogOutboxPutMapper.buildCreateEmojiOutboxPut(
                commerceCatalogOutboxTable,
                generateId(),
                emojiPack.getId(),
                catalogPayload,
                now))
            .build());
  }

  @Override
  public PatchEmojiPackTxnResult patch(PatchEmojiPackTxnCommand command, Instant now) {
    validator.validateTxnPatch(command, now);

    Long nextVer = command.getExpectedVer() + 1L;

    transactWrite(
        TransactWriteItem.builder()
            .update(EmojiTxnRequestMapper.buildPatchEmojiUpdate(
                emojiTable,
                command,
                now,
                nextVer))
            .build(),
        TransactWriteItem.builder()
            .put(EmojiCatalogOutboxPutMapper.buildPatchEmojiOutboxPut(
                commerceCatalogOutboxTable,
                generateId(),
                command.getId(),
                command.getCatalogPayload(),
                now))
            .build());

    return PatchEmojiPackTxnResult.of(command.getId(), nextVer, now);
  }

  @Override
  public ApproveEmojiTxnResult approve(ApproveEmojiPackCommand command, Instant now) {
    validator.validateApprove(command, now);

    transactWrite(
        TransactWriteItem.builder()
            .update(EmojiTxnRequestMapper.buildApproveEmojiUpdate(emojiTable, command, now))
            .build(),
        TransactWriteItem.builder()
            .put(buildApproveOutboxPut(command, now))
            .build());

    return ApproveEmojiTxnResult.of(
        command.getId(),
        command.getBefore().getOwnerSub(),
        command.getBefore().getName(),
        command.getNextStatus(),
        now);
  }

  @Override
  public EmojiImageRef patchImage(PatchEmojiPackImageCommand command, Instant now) {
    validator.validatePatchImage(command, now);

    transactWrite(
        TransactWriteItem.builder()
            .update(EmojiTxnRequestMapper.buildPatchImageUpdate(emojiTable, command, now))
            .build(),
        TransactWriteItem.builder()
            .put(EmojiCatalogOutboxPutMapper.buildPatchEmojiOutboxPut(
                commerceCatalogOutboxTable,
                generateId(),
                command.getEmojiPackId(),
                command.getCatalogPayload(),
                now))
            .build());

    return EmojiTxnRequestMapper.findPatchImageRef(
        command.getEmojiImageRefList(),
        command.getEmojiImageId());
  }

  @Override
  public EmojiImageRef replacePrimaryImage(
      ReplacePrimaryEmojiImageCommand command,
      Instant now
  ) {
    validator.validateReplacePrimaryImage(command, now);

    transactWrite(
        TransactWriteItem.builder()
            .update(EmojiTxnRequestMapper.buildReplacePrimaryImageUpdate(
                emojiTable,
                command,
                now))
            .build(),
        TransactWriteItem.builder()
            .put(EmojiCatalogOutboxPutMapper.buildPatchEmojiOutboxPut(
                commerceCatalogOutboxTable,
                generateId(),
                command.getEmojiPackId(),
                command.getCatalogPayload(),
                now))
            .build());

    return EmojiTxnRequestMapper.findPatchImageRef(
        command.getEmojiImageRefList(),
        command.getEmojiImageId());
  }

  @Override
  public void softDelete(SoftDeleteEmojiPackTxnCommand command, Instant now) {
    validator.validateSoftDelete(command.getId(), now);

    transactWrite(
        TransactWriteItem.builder()
            .update(EmojiTxnRequestMapper.buildSoftDeleteUpdate(
                emojiTable,
                command,
                now))
            .build(),
        TransactWriteItem.builder()
            .put(EmojiCatalogOutboxPutMapper.buildPatchEmojiOutboxPut(
                commerceCatalogOutboxTable,
                generateId(),
                command.getId(),
                command.getCatalogPayloadToJson(),
                now))
            .build());
  }

  @Override
  public void restore(SoftDeleteEmojiPackTxnCommand command, Instant now) {
    validator.validateSoftDelete(command.getId(), now);

    transactWrite(
        TransactWriteItem.builder()
            .update(EmojiTxnRequestMapper.buildRestoreUpdate(
                emojiTable,
                command,
                now))
            .build(),
        TransactWriteItem.builder()
            .put(EmojiCatalogOutboxPutMapper.buildPatchEmojiOutboxPut(
                commerceCatalogOutboxTable,
                generateId(),
                command.getId(),
                command.getCatalogPayloadToJson(),
                now))
            .build());
  }

  @Override
  public EmojiPack refund(RefundEmojiCommand command, Instant now) {
    validator.validateRefund(command, now);

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(emojiTable)
            .key(Map.of(EmojiDdbSchema.FIELD_ID, AttributeValue.fromS(command.getId())))
            .updateExpression(EmojiDdbExpressions.updateRefundEmoji())
            .conditionExpression(EmojiDdbExpressions.conditionRefundEmoji())
            .expressionAttributeNames(EmojiDdbExpressions.namesForEmojiFields())
            .expressionAttributeValues(refundExpressionAttributeValues(command, now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return EmojiItemMapper.toDomain(response.attributes());
    } catch (RuntimeException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    }
  }

  private Map<String, AttributeValue> refundExpressionAttributeValues(
      RefundEmojiCommand command,
      Instant now
  ) {
    return Map.of(
        EmojiDdbExpressions.valueStatus(),
        AttributeValue.fromS(EmojiPackStatus.REFUNDED.getCode()),
        EmojiDdbExpressions.valueRefundReason(),
        AttributeValue.fromS(command.getReasonCode()),
        EmojiDdbExpressions.valueUpdatedAt(),
        AttributeValue.fromN(Long.toString(now.toEpochMilli())),
        EmojiDdbExpressions.valueOne(),
        AttributeValue.fromN("1"),
        EmojiDdbExpressions.valueExpectedVer(),
        AttributeValue.fromN(Long.toString(command.getExpectedVer())),
        EmojiDdbExpressions.valueFalse(),
        AttributeValue.fromBool(false));
  }

  private Put buildApproveOutboxPut(ApproveEmojiPackCommand command, Instant now) {
    if (EmojiPackStatus.REJECTED.equals(command.getNextStatus())) {
      return EmojiCatalogOutboxPutMapper.buildRejectEmojiOutboxPut(
          commerceCatalogOutboxTable,
          generateId(),
          command.getId(),
          command.getCatalogPayload(),
          now);
    }

    return EmojiCatalogOutboxPutMapper.buildApproveEmojiOutboxPut(
        commerceCatalogOutboxTable,
        generateId(),
        command.getId(),
        command.getCatalogPayload(),
        now);
  }

  private void transactWrite(TransactWriteItem... transactWriteItems) {
    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(transactWriteItems)
              .build());
    } catch (TransactionCanceledException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (RuntimeException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  private String generateId() {
    return UUID.randomUUID().toString();
  }

}
