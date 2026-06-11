package com.memecommerce.emoji.infra.repository;

import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.constants.EmojiDdbExpressions;
import com.memecommerce.emoji.infra.constants.EmojiDdbSchema;
import com.memecommerce.emoji.infra.mapper.CreateEmojiItemMapper;
import com.memecommerce.emoji.infra.mapper.EmojiCatalogOutboxPutMapper;
import com.memecommerce.emoji.infra.validator.EmojiValidator;
import com.memecommerce.emoji.port.repository.EmojiTxnRepositoryV1;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.result.PatchEmojiPackTxnResult;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;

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
    // 1) 생성 요청과 생성 시각 검증
    validator.validateCreate(emojiPack, catalogPayload, now);

    // 2) EmojiPack 저장 item 생성
    Map<String, AttributeValue> emojiItem = CreateEmojiItemMapper.toItem(emojiPack);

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
            generateId(),
            emojiPack.getId(),
            catalogPayload,
            now);

    try {
      // 5) EmojiPack과 Commerce Catalog Outbox를 하나의 트랜잭션으로 저장
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().put(emojiPut).build(),
                  TransactWriteItem.builder().put(outboxPut).build())
              .build());
    } catch (TransactionCanceledException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (RuntimeException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public PatchEmojiPackTxnResult patch(PatchEmojiPackTxnCommand command, Instant now) {
    // 1) 수정 트랜잭션 요청과 수정 시각 검증
    validator.validateTxnPatch(command, now);

    // 2) expectedVer 기반으로 다음 버전 계산
    Long nextVer = command.getExpectedVer() + 1L;

    // 3) EmojiPack 수정 Update 요청 구성
    Update emojiUpdate =
        Update.builder()
            .tableName(emojiTable)
            .key(buildEmojiKey(command.getId()))
            .updateExpression(EmojiDdbExpressions.updatePatchTxnEmojiPack())
            .conditionExpression(EmojiDdbExpressions.conditionExistsIdAndOwnerSubAndExpectedVer())
            .expressionAttributeNames(EmojiDdbExpressions.namesForPatchTxnEmojiPack())
            .expressionAttributeValues(buildPatchExpressionAttributeValues(command, now, nextVer))
            .build();

    // 4) Commerce Catalog Outbox 수정 이벤트 Put 요청 구성
    Put outboxPut = buildPatchEmojiOutboxPut(command, now);

    try {
      // 5) EmojiPack 수정과 Commerce Catalog Outbox 생성을 하나의 트랜잭션으로 처리
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(emojiUpdate).build(),
                  TransactWriteItem.builder().put(outboxPut).build())
              .build());

      return PatchEmojiPackTxnResult.of(command.getId(), nextVer, now);
    } catch (TransactionCanceledException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (RuntimeException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public EmojiPack approve(ApproveEmojiPackCommand command, Instant now) {
    validator.validateApprove(command, now);

    Update emojiUpdate =
        Update.builder()
            .tableName(emojiTable)
            .key(buildEmojiKey(command.getId()))
            .updateExpression(EmojiDdbExpressions.updateApproveEmoji())
            .conditionExpression(EmojiDdbExpressions.conditionExistsIdAndStatusPendingAndExpectedVer())
            .expressionAttributeNames(EmojiDdbExpressions.namesForEmojiFields())
            .expressionAttributeValues(buildApproveExpressionAttributeValues(command, now))
            .build();
    Put outboxPut = buildApproveEmojiOutboxPut(command, now);

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(emojiUpdate).build(),
                  TransactWriteItem.builder().put(outboxPut).build())
              .build());

      return command.getBefore()
          .toBuilder()
          .status(command.getNextStatus())
          .emojiImageRefs(command.getReviewedImageRefs())
          .primaryImageKey(resolvePrimaryImageKey(command.getReviewedImageRefs()))
          .updatedAt(now)
          .ver(command.getExpectedVer() + 1L)
          .build();
    } catch (TransactionCanceledException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (RuntimeException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public EmojiImageRef patchImage(PatchEmojiPackImageCommand command, Instant now) {
    validator.validatePatchImage(command, now);

    Update emojiUpdate =
        Update.builder()
            .tableName(emojiTable)
            .key(buildEmojiKey(command.getEmojiPackId()))
            .updateExpression(EmojiDdbExpressions.updatePatchEmoji())
            .conditionExpression(EmojiDdbExpressions.conditionExistsIdAndOwnerSubAndExpectedVer())
            .expressionAttributeNames(EmojiDdbExpressions.namesForEmojiFields())
            .expressionAttributeValues(buildPatchImageExpressionAttributeValues(command, now))
            .build();
    Put outboxPut = buildPatchImageOutboxPut(command, now);

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(emojiUpdate).build(),
                  TransactWriteItem.builder().put(outboxPut).build())
              .build());

      return findPatchImageRef(command.getEmojiImageRefList(), command.getEmojiImageId());
    } catch (TransactionCanceledException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (RuntimeException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public EmojiImageRef replacePrimaryImage(
      ReplacePrimaryEmojiImageCommand command,
      Instant now
  ) {
    validator.validateReplacePrimaryImage(command, now);

    Update emojiUpdate =
        Update.builder()
            .tableName(emojiTable)
            .key(buildEmojiKey(command.getEmojiPackId()))
            .updateExpression(EmojiDdbExpressions.updateReplacePrimaryEmojiImage())
            .conditionExpression(
                EmojiDdbExpressions.conditionExistsIdAndOwnerSubAndExpectedVer()
                    + " AND "
                    + "#status <> "
                    + EmojiDdbExpressions.valueRejected())
            .expressionAttributeNames(EmojiDdbExpressions.namesForEmojiFields())
            .expressionAttributeValues(buildReplacePrimaryExpressionAttributeValues(command, now))
            .build();
    Put outboxPut = buildReplacePrimaryOutboxPut(command, now);

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(emojiUpdate).build(),
                  TransactWriteItem.builder().put(outboxPut).build())
              .build());

      return findPatchImageRef(command.getEmojiImageRefList(), command.getEmojiImageId());
    } catch (TransactionCanceledException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (RuntimeException exception) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  private Map<String, AttributeValue> buildEmojiKey(String id) {
    return Map.of(
        EmojiDdbSchema.FIELD_ID,
        AttributeValue.fromS(id));
  }

  private Map<String, AttributeValue> buildPatchExpressionAttributeValues(
      PatchEmojiPackTxnCommand command,
      Instant now,
      Long nextVer
  ) {
    return Map.ofEntries(
        Map.entry(EmojiDdbExpressions.valueName(), stringAttribute(command.getName())),
        Map.entry(EmojiDdbExpressions.valueDescription(), stringAttribute(command.getDescription())),
        Map.entry(EmojiDdbExpressions.valueOwnerSub(), stringAttribute(command.getOwnerSub())),
        Map.entry(EmojiDdbExpressions.valueIsDerivative(), boolAttribute(command.isDerivative())),
        Map.entry(
            EmojiDdbExpressions.valueEmojiImageRefs(),
            imageRefListAttribute(command.getEmojiImageRefList())),
        Map.entry(EmojiDdbExpressions.valueTags(), tagListAttribute(command.getTags())),
        Map.entry(EmojiDdbExpressions.valuePrice(), numberAttribute(command.getPrice().toPlainString())),
        Map.entry(EmojiDdbExpressions.valueSaleStartAt(), instantAttribute(command.getSaleStartAt())),
        Map.entry(EmojiDdbExpressions.valueSaleEndAt(), instantAttribute(command.getSaleEndAt())),
        Map.entry(EmojiDdbExpressions.valueSearchable(), boolAttribute(command.isSearchable())),
        Map.entry(
            EmojiDdbExpressions.valueSearchBoostScore(),
            numberAttribute(command.getSearchBoostScore())),
        Map.entry(
            EmojiDdbExpressions.valueStatus(),
            stringAttribute(EmojiPackStatus.REVIEW_PENDING.getCode())),
        Map.entry(EmojiDdbExpressions.valueUpdatedAt(), instantAttribute(now)),
        Map.entry(EmojiDdbExpressions.valueExpectedVer(), numberAttribute(command.getExpectedVer())),
        Map.entry(EmojiDdbExpressions.valueNextVer(), numberAttribute(nextVer)));
  }

  private AttributeValue imageRefListAttribute(List<PatchEmojiImageCommand> imageCommands) {
    return AttributeValue.builder()
        .l(imageCommands.stream()
            .map(this::imageRefAttribute)
            .toList())
        .build();
  }

  private AttributeValue imageRefListFromRefsAttribute(List<EmojiImageRef> imageRefs) {
    return AttributeValue.builder()
        .l(imageRefs.stream()
            .map(this::imageRefAttribute)
            .toList())
        .build();
  }

  private AttributeValue imageRefAttribute(PatchEmojiImageCommand command) {
    Map<String, AttributeValue> map = new java.util.LinkedHashMap<>();
    map.put(EmojiDdbSchema.FIELD_ID, stringAttribute(command.getId()));
    map.put(EmojiDdbSchema.FIELD_FILE_ID, stringAttribute(command.getFileId()));
    map.put(EmojiDdbSchema.FIELD_FILE_KEY, stringAttribute(command.getFileKey()));
    map.put(EmojiDdbSchema.FIELD_ORIGINAL_FILENAME, stringAttribute(command.getOriginalFilename()));
    map.put(EmojiDdbSchema.FIELD_MIME_TYPE, stringAttribute(command.getContentType()));
    map.put(EmojiDdbSchema.FIELD_SIZE, numberAttribute(command.getSize()));
    map.put(EmojiDdbSchema.FIELD_PRIMARY, boolAttribute(command.getIsPrimary()));
    map.put(EmojiDdbSchema.FIELD_STATUS, stringAttribute(resolveStatus(command)));
    if (command.getRejectReason() != null && !command.getRejectReason().isBlank()) {
      map.put(EmojiDdbSchema.FIELD_REJECT_REASON, stringAttribute(command.getRejectReason()));
    }
    return AttributeValue.fromM(map);
  }

  private AttributeValue imageRefAttribute(EmojiImageRef imageRef) {
    Map<String, AttributeValue> map = new java.util.LinkedHashMap<>();
    map.put(EmojiDdbSchema.FIELD_ID, stringAttribute(imageRef.getId()));
    map.put(EmojiDdbSchema.FIELD_FILE_ID, stringAttribute(imageRef.getFileId()));
    map.put(EmojiDdbSchema.FIELD_FILE_KEY, stringAttribute(imageRef.getFileKey()));
    map.put(EmojiDdbSchema.FIELD_ORIGINAL_FILENAME, stringAttribute(imageRef.getOriginalFilename()));
    map.put(EmojiDdbSchema.FIELD_MIME_TYPE, stringAttribute(imageRef.getMimeType()));
    map.put(EmojiDdbSchema.FIELD_SIZE, numberAttribute(imageRef.getSize()));
    map.put(EmojiDdbSchema.FIELD_PRIMARY, boolAttribute(imageRef.isPrimary()));
    map.put(EmojiDdbSchema.FIELD_STATUS, stringAttribute(resolveStatus(imageRef)));
    if (imageRef.getRejectReason() != null && !imageRef.getRejectReason().isBlank()) {
      map.put(EmojiDdbSchema.FIELD_REJECT_REASON, stringAttribute(imageRef.getRejectReason()));
    }
    return AttributeValue.fromM(map);
  }

  private AttributeValue tagListAttribute(List<CatalogTag> tags) {
    return AttributeValue.fromL(
        tags.stream()
            .map(tag -> stringAttribute(tag.getCode()))
            .toList());
  }

  private AttributeValue stringAttribute(String value) {
    return AttributeValue.fromS(value == null ? "" : value);
  }

  private AttributeValue boolAttribute(Boolean value) {
    return AttributeValue.fromBool(Boolean.TRUE.equals(value));
  }

  private AttributeValue numberAttribute(Number value) {
    return AttributeValue.fromN(String.valueOf(value));
  }

  private AttributeValue numberAttribute(String value) {
    return AttributeValue.fromN(value);
  }

  private AttributeValue instantAttribute(Instant instant) {
    return AttributeValue.fromN(String.valueOf(instant.toEpochMilli()));
  }

  private Put buildPatchEmojiOutboxPut(PatchEmojiPackTxnCommand command, Instant now) {
    return EmojiCatalogOutboxPutMapper.buildPatchEmojiOutboxPut(
        commerceCatalogOutboxTable,
        generateId(),
        command.getId(),
        command.getCatalogPayload(),
        now);
  }

  private Put buildApproveEmojiOutboxPut(ApproveEmojiPackCommand command, Instant now) {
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

  private Put buildPatchImageOutboxPut(PatchEmojiPackImageCommand command, Instant now) {
    return EmojiCatalogOutboxPutMapper.buildPatchEmojiOutboxPut(
        commerceCatalogOutboxTable,
        generateId(),
        command.getEmojiPackId(),
        command.getCatalogPayload(),
        now);
  }

  private Put buildReplacePrimaryOutboxPut(
      ReplacePrimaryEmojiImageCommand command,
      Instant now
  ) {
    return EmojiCatalogOutboxPutMapper.buildPatchEmojiOutboxPut(
        commerceCatalogOutboxTable,
        generateId(),
        command.getEmojiPackId(),
        command.getCatalogPayload(),
        now);
  }

  private Map<String, AttributeValue> buildApproveExpressionAttributeValues(
      ApproveEmojiPackCommand command,
      Instant now
  ) {
    return Map.of(
        EmojiDdbExpressions.valuePending(),
        stringAttribute(EmojiPackStatus.REVIEW_PENDING.getCode()),
        EmojiDdbExpressions.valueStatus(),
        stringAttribute(command.getNextStatus().getCode()),
        EmojiDdbExpressions.valueEmojiImageRefs(),
        imageRefListFromRefsAttribute(command.getReviewedImageRefs()),
        EmojiDdbExpressions.valueUpdatedAt(),
        instantAttribute(now),
        EmojiDdbExpressions.valueExpectedVer(),
        numberAttribute(command.getExpectedVer()),
        EmojiDdbExpressions.valueOne(),
        numberAttribute(1L));
  }

  private Map<String, AttributeValue> buildPatchImageExpressionAttributeValues(
      PatchEmojiPackImageCommand command,
      Instant now
  ) {
    return Map.ofEntries(
        Map.entry(
            EmojiDdbExpressions.valuePending(),
            stringAttribute(EmojiPackStatus.REVIEW_PENDING.getCode())),
        Map.entry(EmojiDdbExpressions.valueName(), stringAttribute(command.getName())),
        Map.entry(
            EmojiDdbExpressions.valueDescription(),
            stringAttribute(command.getDescription())),
        Map.entry(EmojiDdbExpressions.valueOwnerSub(), stringAttribute(command.getOwnerSub())),
        Map.entry(
            EmojiDdbExpressions.valuePrimaryImageKey(),
            stringAttribute(resolvePrimaryImageKeyFromCommands(command.getEmojiImageRefList()))),
        Map.entry(
            EmojiDdbExpressions.valueEmojiImageRefs(),
            imageRefListAttribute(command.getEmojiImageRefList())),
        Map.entry(EmojiDdbExpressions.valueUpdatedAt(), instantAttribute(now)),
        Map.entry(EmojiDdbExpressions.valueExpectedVer(), numberAttribute(command.getExpectedVer())),
        Map.entry(EmojiDdbExpressions.valueOne(), numberAttribute(1L)));
  }

  private Map<String, AttributeValue> buildReplacePrimaryExpressionAttributeValues(
      ReplacePrimaryEmojiImageCommand command,
      Instant now
  ) {
    return Map.ofEntries(
        Map.entry(EmojiDdbExpressions.valueOwnerSub(), stringAttribute(command.getOwnerSub())),
        Map.entry(
            EmojiDdbExpressions.valuePrimaryImageKey(),
            stringAttribute(resolvePrimaryImageKeyFromCommands(command.getEmojiImageRefList()))),
        Map.entry(
            EmojiDdbExpressions.valueEmojiImageRefs(),
            imageRefListAttribute(command.getEmojiImageRefList())),
        Map.entry(EmojiDdbExpressions.valueUpdatedAt(), instantAttribute(now)),
        Map.entry(EmojiDdbExpressions.valueExpectedVer(), numberAttribute(command.getExpectedVer())),
        Map.entry(
            EmojiDdbExpressions.valueRejected(),
            stringAttribute(EmojiPackStatus.REJECTED.getCode())),
        Map.entry(EmojiDdbExpressions.valueOne(), numberAttribute(1L)));
  }

  private String resolveStatus(PatchEmojiImageCommand command) {
    EmojiImageStatus status = command.getStatus();
    return (status == null ? EmojiImageStatus.PENDING : status).getCode();
  }

  private String resolveStatus(EmojiImageRef imageRef) {
    EmojiImageStatus status = imageRef.getStatus();
    return (status == null ? EmojiImageStatus.PENDING : status).getCode();
  }

  private String resolvePrimaryImageKey(List<EmojiImageRef> imageRefs) {
    return imageRefs.stream()
        .filter(imageRef -> Boolean.TRUE.equals(imageRef.isPrimary()))
        .map(EmojiImageRef::getFileKey)
        .findFirst()
        .orElse("");
  }

  private String resolvePrimaryImageKeyFromCommands(List<PatchEmojiImageCommand> imageCommands) {
    return imageCommands.stream()
        .filter(command -> Boolean.TRUE.equals(command.getIsPrimary()))
        .map(PatchEmojiImageCommand::getFileKey)
        .findFirst()
        .orElse("");
  }

  private EmojiImageRef findPatchImageRef(
      List<PatchEmojiImageCommand> imageCommands,
      String emojiImageId
  ) {
    return imageCommands.stream()
        .filter(command -> emojiImageId.equals(command.getId()))
        .findFirst()
        .map(this::toImageRef)
        .orElseThrow(() -> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND_IMAGE_REF));
  }

  private EmojiImageRef toImageRef(PatchEmojiImageCommand command) {
    return EmojiImageRef.Builder.builder()
        .id(command.getId())
        .fileId(command.getFileId())
        .fileKey(command.getFileKey())
        .originalFilename(command.getOriginalFilename())
        .mimeType(command.getContentType())
        .size(command.getSize())
        .primary(command.getIsPrimary())
        .status(command.getStatus())
        .rejectReason(command.getRejectReason())
        .build();
  }

  private String generateId() {
    return UUID.randomUUID().toString();
  }
}
