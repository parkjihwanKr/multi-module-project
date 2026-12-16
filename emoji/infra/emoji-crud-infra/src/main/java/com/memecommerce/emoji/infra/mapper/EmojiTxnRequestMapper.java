package com.memecommerce.emoji.infra.mapper;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.ddb.constants.EmojiDdbExpressions;
import com.memecommerce.emoji.infra.ddb.constants.EmojiDdbTokens;
import com.memecommerce.emoji.infra.ddb.schema.EmojiDdbSchema;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.SoftDeleteEmojiPackTxnCommand;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.Update;

public final class EmojiTxnRequestMapper {

  private EmojiTxnRequestMapper() {}

  public static Put buildCreateEmojiPut(String emojiTable, EmojiPack emojiPack) {
    return Put.builder()
        .tableName(emojiTable)
        .item(CreateEmojiItemMapper.toItem(emojiPack))
        .conditionExpression(EmojiDdbExpressions.conditionAttributeNotExistsId())
        .expressionAttributeNames(EmojiDdbExpressions.namesForCreateEmojiPut())
        .build();
  }

  public static Update buildPatchEmojiUpdate(
      String emojiTable,
      PatchEmojiPackTxnCommand command,
      Instant now,
      Long nextVer
  ) {
    return Update.builder()
        .tableName(emojiTable)
        .key(buildEmojiKey(command.getId()))
        .updateExpression(EmojiDdbExpressions.updatePatchTxnEmojiPack())
        .conditionExpression(EmojiDdbExpressions.conditionExistsIdAndOwnerSubAndExpectedVer())
        .expressionAttributeNames(EmojiDdbExpressions.namesForPatchTxnEmojiPack())
        .expressionAttributeValues(buildPatchExpressionAttributeValues(command, now, nextVer))
        .build();
  }

  public static Update buildApproveEmojiUpdate(
      String emojiTable,
      ApproveEmojiPackCommand command,
      Instant now
  ) {
    return Update.builder()
        .tableName(emojiTable)
        .key(buildEmojiKey(command.getId()))
        .updateExpression(EmojiDdbExpressions.updateApproveEmoji())
        .conditionExpression(EmojiDdbExpressions.conditionExistsIdAndStatusPendingAndExpectedVer())
        .expressionAttributeNames(EmojiDdbExpressions.namesForApproveEmoji())
        .expressionAttributeValues(buildApproveExpressionAttributeValues(command, now))
        .build();
  }

  public static Update buildPatchImageUpdate(
      String emojiTable,
      PatchEmojiPackImageCommand command,
      Instant now
  ) {
    return Update.builder()
        .tableName(emojiTable)
        .key(buildEmojiKey(command.getEmojiPackId()))
        .updateExpression(EmojiDdbExpressions.updatePatchEmoji())
        .conditionExpression(EmojiDdbExpressions.conditionExistsIdAndOwnerSubAndExpectedVer())
        .expressionAttributeNames(EmojiDdbExpressions.namesForEmojiFields())
        .expressionAttributeValues(buildPatchImageExpressionAttributeValues(command, now))
        .build();
  }

  public static Update buildReplacePrimaryImageUpdate(
      String emojiTable,
      ReplacePrimaryEmojiImageCommand command,
      Instant now
  ) {
    return Update.builder()
        .tableName(emojiTable)
        .key(buildEmojiKey(command.getEmojiPackId()))
        .updateExpression(EmojiDdbExpressions.updateReplacePrimaryEmojiImage())
        .conditionExpression(
            EmojiDdbExpressions.conditionExistsIdAndOwnerSubAndExpectedVer()
                + " AND #status <> "
                + EmojiDdbExpressions.valueRejected())
        .expressionAttributeNames(EmojiDdbExpressions.namesForEmojiFields())
        .expressionAttributeValues(buildReplacePrimaryExpressionAttributeValues(command, now))
        .build();
  }

  public static Update buildSoftDeleteUpdate(
      String emojiTable,
      SoftDeleteEmojiPackTxnCommand command,
      Instant now
  ) {
    return Update.builder()
        .tableName(emojiTable)
        .key(buildEmojiKey(command.getId()))
        .updateExpression(EmojiDdbExpressions.updateSoftDeleteEmoji())
        .conditionExpression(
            EmojiDdbExpressions
                .conditionExistsIdAndOwnerSubAndExpectedVerAndNotDeletedAndNotRejected())
        .expressionAttributeNames(EmojiDdbExpressions.namesForEmojiFields())
        .expressionAttributeValues(buildSoftDeleteExpressionAttributeValues(command, now))
        .build();
  }

  public static Update buildRestoreUpdate(
      String emojiTable,
      SoftDeleteEmojiPackTxnCommand command,
      Instant now
  ) {
    return Update.builder()
        .tableName(emojiTable)
        .key(buildEmojiKey(command.getId()))
        .updateExpression(EmojiDdbExpressions.updateRestoreEmoji())
        .conditionExpression(
            EmojiDdbExpressions
                .conditionExistsIdAndOwnerSubAndExpectedVerAndDeletedAndNotRejected())
        .expressionAttributeNames(EmojiDdbExpressions.namesForEmojiFields())
        .expressionAttributeValues(buildRestoreExpressionAttributeValues(command, now))
        .build();
  }

  public static EmojiImageRef findPatchImageRef(
      List<PatchEmojiImageCommand> imageCommands,
      String emojiImageId
  ) {
    return imageCommands.stream()
        .filter(command -> emojiImageId.equals(command.getId()))
        .findFirst()
        .map(EmojiTxnRequestMapper::toImageRef)
        .orElseThrow(() -> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND_IMAGE_REF));
  }

  public static String resolvePrimaryImageKey(List<EmojiImageRef> imageRefs) {
    return imageRefs.stream()
        .filter(imageRef -> Boolean.TRUE.equals(imageRef.isPrimary()))
        .map(EmojiImageRef::getFileKey)
        .findFirst()
        .orElse("");
  }

  private static Map<String, AttributeValue> buildEmojiKey(String id) {
    return Map.of(
        EmojiDdbSchema.FIELD_ID,
        AttributeValue.fromS(id));
  }

  private static Map<String, AttributeValue> buildPatchExpressionAttributeValues(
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

  private static Map<String, AttributeValue> buildApproveExpressionAttributeValues(
      ApproveEmojiPackCommand command,
      Instant now
  ) {
    return Map.of(
        EmojiDdbExpressions.valuePending(),
        stringAttribute(EmojiPackStatus.REVIEW_PENDING.getCode()),
        EmojiDdbExpressions.valueStatus(),
        stringAttribute(command.getNextStatus().getCode()),
        EmojiDdbTokens.VALUE_COMMISSION_REJECT_REASON,
        command.getCommissionRejectReason() == null
            ? AttributeValue.fromNul(true)
            : stringAttribute(command.getCommissionRejectReason().getCode()),
        EmojiDdbExpressions.valuePreviousStatus(),
        stringAttribute(command.getBefore().getStatus().getCode()),
        EmojiDdbExpressions.valueEmojiImageRefs(),
        imageRefListFromRefsAttribute(command.getReviewedImageRefs()),
        EmojiDdbExpressions.valueUpdatedAt(),
        instantAttribute(now),
        EmojiDdbExpressions.valueExpectedVer(),
        numberAttribute(command.getExpectedVer()),
        EmojiDdbExpressions.valueOne(),
        numberAttribute(1L));
  }

  private static Map<String, AttributeValue> buildPatchImageExpressionAttributeValues(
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

  private static Map<String, AttributeValue> buildReplacePrimaryExpressionAttributeValues(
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

  private static Map<String, AttributeValue> buildSoftDeleteExpressionAttributeValues(
      SoftDeleteEmojiPackTxnCommand command,
      Instant now
  ) {
    return Map.of(
        EmojiDdbExpressions.valueOwnerSub(),
        stringAttribute(command.getOwnerSub()),
        EmojiDdbExpressions.valueUpdatedAt(),
        instantAttribute(now),
        EmojiDdbExpressions.valueExpectedVer(),
        numberAttribute(command.getExpectedVer()),
        EmojiDdbExpressions.valueRejected(),
        stringAttribute(EmojiPackStatus.REJECTED.getCode()),
        EmojiDdbExpressions.valueStatus(),
        stringAttribute(EmojiPackStatus.DELETED.getCode()),
        EmojiDdbExpressions.valueFalse(),
        boolAttribute(false),
        EmojiDdbExpressions.valueTrue(),
        boolAttribute(true),
        EmojiDdbExpressions.valueDeleteAt(),
        instantAttribute(now),
        EmojiDdbExpressions.valueOne(),
        numberAttribute(1L));
  }

  private static Map<String, AttributeValue> buildRestoreExpressionAttributeValues(
      SoftDeleteEmojiPackTxnCommand command,
      Instant now
  ) {
    return Map.of(
        EmojiDdbExpressions.valueOwnerSub(),
        stringAttribute(command.getOwnerSub()),
        EmojiDdbExpressions.valueUpdatedAt(),
        instantAttribute(now),
        EmojiDdbExpressions.valueExpectedVer(),
        numberAttribute(command.getExpectedVer()),
        EmojiDdbExpressions.valueRejected(),
        stringAttribute(EmojiPackStatus.REJECTED.getCode()),
        EmojiDdbExpressions.valueStatus(),
        stringAttribute(EmojiPackStatus.REVIEW_PENDING.getCode()),
        EmojiDdbExpressions.valueFalse(),
        boolAttribute(false),
        EmojiDdbExpressions.valueTrue(),
        boolAttribute(true),
        EmojiDdbExpressions.valueOne(),
        numberAttribute(1L));
  }

  private static AttributeValue imageRefListAttribute(List<PatchEmojiImageCommand> imageCommands) {
    return AttributeValue.builder()
        .l(imageCommands.stream()
            .map(EmojiTxnRequestMapper::imageRefAttribute)
            .toList())
        .build();
  }

  private static AttributeValue imageRefListFromRefsAttribute(List<EmojiImageRef> imageRefs) {
    return AttributeValue.builder()
        .l(imageRefs.stream()
            .map(EmojiTxnRequestMapper::imageRefAttribute)
            .toList())
        .build();
  }

  private static AttributeValue imageRefAttribute(PatchEmojiImageCommand command) {
    Map<String, AttributeValue> map = new LinkedHashMap<>();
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

  private static AttributeValue imageRefAttribute(EmojiImageRef imageRef) {
    Map<String, AttributeValue> map = new LinkedHashMap<>();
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

  private static AttributeValue tagListAttribute(List<CatalogTag> tags) {
    return AttributeValue.fromL(
        tags.stream()
            .map(tag -> stringAttribute(tag.getCode()))
            .toList());
  }

  private static AttributeValue stringAttribute(String value) {
    return AttributeValue.fromS(value == null ? "" : value);
  }

  private static AttributeValue boolAttribute(Boolean value) {
    return AttributeValue.fromBool(Boolean.TRUE.equals(value));
  }

  private static AttributeValue numberAttribute(Number value) {
    return AttributeValue.fromN(String.valueOf(value));
  }

  private static AttributeValue numberAttribute(String value) {
    return AttributeValue.fromN(value);
  }

  private static AttributeValue instantAttribute(Instant instant) {
    return AttributeValue.fromN(String.valueOf(instant.toEpochMilli()));
  }

  private static String resolveStatus(PatchEmojiImageCommand command) {
    EmojiImageStatus status = command.getStatus();
    return (status == null ? EmojiImageStatus.PENDING : status).getCode();
  }

  private static String resolveStatus(EmojiImageRef imageRef) {
    EmojiImageStatus status = imageRef.getStatus();
    return (status == null ? EmojiImageStatus.PENDING : status).getCode();
  }

  private static String resolvePrimaryImageKeyFromCommands(
      List<PatchEmojiImageCommand> imageCommands
  ) {
    return imageCommands.stream()
        .filter(command -> Boolean.TRUE.equals(command.getIsPrimary()))
        .map(PatchEmojiImageCommand::getFileKey)
        .findFirst()
        .orElse("");
  }

  private static EmojiImageRef toImageRef(PatchEmojiImageCommand command) {
    return EmojiImageRef.builder()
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
}
