package com.memecommerce.emoji.infra.validator;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackRefundReason;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.ddb.schema.EmojiDdbSchema;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.command.RefundEmojiCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.decision.ApproveEmojiPackImageDecision;
import com.memecommerce.emoji.port.usecase.query.GetEmojiSummaryQuery;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class EmojiValidator {

  public void validateCreate(EmojiPack emojiPack, String catalogPayloadToJson, Instant now) {
    requireNonNull("emojiPack", emojiPack);
    validateId(emojiPack.getId());
    requireNonBlank(EmojiDdbSchema.FIELD_OWNER_SUB, emojiPack.getOwnerSub());
    requireNonBlank(EmojiDdbSchema.FIELD_NAME, emojiPack.getName());
    requireNonNull(EmojiDdbSchema.FIELD_CREATED_AT, emojiPack.getCreatedAt());
    requireNonNull(EmojiDdbSchema.FIELD_UPDATED_AT, emojiPack.getUpdatedAt());
    requireNonNull(EmojiDdbSchema.FIELD_VER, emojiPack.getVer());
    requireNonNull(EmojiDdbSchema.FIELD_STATUS, emojiPack.getStatus());
    requirePositive(EmojiDdbSchema.FIELD_VER, emojiPack.getVer());

    requireText("catalogPayloadToJson", catalogPayloadToJson);
    requireNonNull("now", now);
  }

  public void validateId(String id) {
    requireNonBlank(EmojiDdbSchema.FIELD_ID, id);
  }

  public void validateOwnerSub(String ownerSub) {
    requireNonBlank(EmojiDdbSchema.FIELD_OWNER_SUB, ownerSub);
  }

  public void validateFindByIds(Set<String> ids) {
    if (ids == null) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, "ids must not be null");
    }
  }

  public void validateGetSummaries(GetEmojiSummaryQuery query) {
    requireNonNull("query", query);
    requireNonNull("pageRequest", query.getPageRequest());
    Integer size = query.getSize();
    requireNonNull("pageRequest.size", size);
    requirePositive("pageRequest.size", size.longValue());
    if (query.isMine()) {
      requireNonBlank(EmojiDdbSchema.FIELD_OWNER_SUB, query.getOwnerSub());
    }
  }

  public void validatePatch(PatchEmojiPackCommand command, Instant now) {
    requireNonNull("patchEmojiPackCommand", command);
    validateId(command.getId());
    requireNonBlank(EmojiDdbSchema.FIELD_OWNER_SUB, command.getOwnerSub());
    requireNonBlank(EmojiDdbSchema.FIELD_NAME, command.getName());
    requireNonNull("emojiImageRefList", command.getEmojiImageRefList());
    if (command.getEmojiImageRefList().isEmpty()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "emojiImageRefList must not be empty");
    }
    requirePositive("expectedVer", command.getExpectedVer());
    requireNonNull("now", now);
  }

  public void validateTxnPatch(PatchEmojiPackTxnCommand command, Instant now){
    requireNonNull("command", command);
    requireNonNull("now", now);
  }

  public void validateApprove(ApproveEmojiPackCommand command, Instant now) {
    requireNonNull("approveEmojiPackCommand", command);
    validateId(command.getId());
    requireNonBlank("sub", command.getSub());
    requireNonNull("emojiImageRefs", command.getEmojiImageRefs());
    if (command.getEmojiImageRefs().isEmpty()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "emojiImageRefs must not be empty");
    }
    requireNonNull("imageDecisions", command.getImageDecisions());
    if (command.getImageDecisions().isEmpty()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "imageDecisions must not be empty");
    }
    requirePositive("expectedVer", command.getExpectedVer());
    requireNonNull("now", now);
  }

  public void validateImageDecisions(
      List<EmojiImageRef> imageRefs,
      List<ApproveEmojiPackImageDecision> decisions) {
    requireNonNull("imageRefs", imageRefs);
    requireNonNull("imageDecisions", decisions);
    if (imageRefs.stream().anyMatch(imageRef -> imageRef == null || imageRef.getId() == null
        || imageRef.getId().isBlank())) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "emojiImageRefs must not contain null or blank image ids");
    }
    if (decisions.stream().anyMatch(decision -> decision == null || decision.getId() == null
        || decision.getId().isBlank())) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "imageDecisions must not contain null or blank image ids");
    }

    Set<String> decisionIds = decisions.stream()
        .map(ApproveEmojiPackImageDecision::getId)
        .collect(Collectors.toSet());
    if (decisionIds.size() != decisions.size()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "imageDecisions must not contain duplicate image ids");
    }

    Set<String> imageRefIds = imageRefs.stream()
        .map(EmojiImageRef::getId)
        .collect(Collectors.toSet());
    if (!imageRefIds.equals(decisionIds)) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "imageDecisions must include every emoji image id exactly once");
    }
  }

  public void validateSoftDelete(String id, Instant now) {
    validateId(id);
    requireNonNull("now", now);
  }

  public void validateRestore(String id, Instant now) {
    validateId(id);
    requireNonNull("now", now);
  }

  public void validateRefund(RefundEmojiCommand command, Instant now) {
    requireNonNull("command", command);
    validateId(command.getId());
    requirePositive("expectedVer", command.getExpectedVer());
    requireNonBlank(EmojiDdbSchema.FIELD_REFUND_REASON, command.getReasonCode());
    EmojiPackRefundReason.fromCode(command.getReasonCode());
    requireNonNull("now", now);
  }

  public void validatePatchImage(PatchEmojiPackImageCommand command, Instant now){
    requireNonNull("patchEmojiPackImageCommand", command);
    requireNonBlank("emojiPackId", command.getEmojiPackId());
    requireNonBlank(EmojiDdbSchema.FIELD_OWNER_SUB, command.getOwnerSub());
    requireNonBlank(EmojiDdbSchema.FIELD_NAME, command.getName());
    requireNonBlank("emojiImageId", command.getEmojiImageId());
    requireNonNull("emojiImageRefList", command.getEmojiImageRefList());
    if (command.getEmojiImageRefList().isEmpty()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "emojiImageRefList must not be empty");
    }
    requirePositive("expectedVer", command.getExpectedVer());
    requireNonNull("now", now);
  }

  public void validateReplacePrimaryImage(
      ReplacePrimaryEmojiImageCommand command,
      Instant now) {
    requireNonNull("replacePrimaryEmojiImageCommand", command);
    requireNonBlank("emojiPackId", command.getEmojiPackId());
    requireNonBlank(EmojiDdbSchema.FIELD_OWNER_SUB, command.getOwnerSub());
    requireNonBlank("emojiImageId", command.getEmojiImageId());
    requireNonNull("emojiImageRefList", command.getEmojiImageRefList());
    if (command.getEmojiImageRefList().isEmpty()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "emojiImageRefList must not be empty");
    }
    requirePositive("expectedVer", command.getExpectedVer());
    requireNonNull("now", now);
  }

  private void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, fieldName);
    }
  }

  private void requireNonNull(String fieldName, Object value) {
    if (value == null) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, fieldName);
    }
  }

  private void requirePositive(String fieldName, Long value) {
    if (value == null || value <= 0L) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, fieldName);
    }
  }

  private static void requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
  }
}
