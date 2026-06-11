package com.memecommerce.emoji.infra.repository;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.mapper.EmojiCatalogOutboxPutMapper;
import com.memecommerce.emoji.infra.mapper.EmojiTxnRequestMapper;
import com.memecommerce.emoji.infra.validator.EmojiValidator;
import com.memecommerce.emoji.port.repository.EmojiTxnRepositoryV1;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.SoftDeleteEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.result.PatchEmojiPackTxnResult;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;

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
    // 1) EmojiPack 생성 트랜잭션 요청 검증
    validator.validateCreate(emojiPack, catalogPayload, now);

    // 2) EmojiPack 생성과 Commerce Catalog Outbox 저장을 하나의 트랜잭션으로 처리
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
    // 1) EmojiPack 수정 트랜잭션 요청 검증
    validator.validateTxnPatch(command, now);

    // 2) expectedVer 기반 다음 버전 계산
    Long nextVer = command.getExpectedVer() + 1L;

    // 3) EmojiPack 수정과 Commerce Catalog Outbox 저장을 하나의 트랜잭션으로 처리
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

    // 4) EmojiPack 수정 결과 반환
    return PatchEmojiPackTxnResult.of(command.getId(), nextVer, now);
  }

  @Override
  public EmojiPack approve(ApproveEmojiPackCommand command, Instant now) {
    // 1) EmojiPack 승인 트랜잭션 요청 검증
    validator.validateApprove(command, now);

    // 2) EmojiPack 승인과 Commerce Catalog Outbox 저장을 하나의 트랜잭션으로 처리
    transactWrite(
        TransactWriteItem.builder()
            .update(EmojiTxnRequestMapper.buildApproveEmojiUpdate(emojiTable, command, now))
            .build(),
        TransactWriteItem.builder()
            .put(buildApproveOutboxPut(command, now))
            .build());

    // 3) 승인 이후 상태를 응답용 도메인으로 재구성
    return command.getBefore()
        .toBuilder()
        .previousStatus(command.getBefore().getStatus())
        .status(command.getNextStatus())
        .emojiImageRefs(command.getReviewedImageRefs())
        .primaryImageKey(EmojiTxnRequestMapper.resolvePrimaryImageKey(
            command.getReviewedImageRefs()))
        .updatedAt(now)
        .ver(command.getExpectedVer() + 1L)
        .build();
  }

  @Override
  public EmojiImageRef patchImage(PatchEmojiPackImageCommand command, Instant now) {
    // 1) EmojiPack 이미지 수정 트랜잭션 요청 검증
    validator.validatePatchImage(command, now);

    // 2) EmojiPack 이미지 수정과 Commerce Catalog Outbox 저장을 하나의 트랜잭션으로 처리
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

    // 3) 수정된 이미지 참조 반환
    return EmojiTxnRequestMapper.findPatchImageRef(
        command.getEmojiImageRefList(),
        command.getEmojiImageId());
  }

  @Override
  public EmojiImageRef replacePrimaryImage(
      ReplacePrimaryEmojiImageCommand command,
      Instant now
  ) {
    // 1) EmojiPack 대표 이미지 변경 트랜잭션 요청 검증
    validator.validateReplacePrimaryImage(command, now);

    // 2) EmojiPack 대표 이미지 변경과 Commerce Catalog Outbox 저장을 하나의 트랜잭션으로 처리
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

    // 3) 변경된 대표 이미지 참조 반환
    return EmojiTxnRequestMapper.findPatchImageRef(
        command.getEmojiImageRefList(),
        command.getEmojiImageId());
  }

  @Override
  public void softDelete(SoftDeleteEmojiPackTxnCommand command, Instant now) {
    // 1) EmojiPack 소프트 삭제 트랜잭션 요청 검증
    validator.validateSoftDelete(command.getId(), now);

    // 2) EmojiPack 소프트 삭제와 Commerce Catalog Outbox 저장을 하나의 트랜잭션으로 처리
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
    // 1) EmojiPack 복구 트랜잭션 요청 검증
    validator.validateSoftDelete(command.getId(), now);

    // 2) EmojiPack 복구와 Commerce Catalog Outbox 저장을 하나의 트랜잭션으로 처리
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