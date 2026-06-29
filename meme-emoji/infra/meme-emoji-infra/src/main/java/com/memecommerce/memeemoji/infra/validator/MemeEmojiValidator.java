package com.memecommerce.memeemoji.infra.validator;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCancelReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackRefundReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.infra.ddb.schema.MemeEmojiDdbSchema;
import com.memecommerce.memeemoji.port.usecase.command.RefundMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiFinalTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.PatchMemeEmojiTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.RejectMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.RejectMemeEmojiFinalTxnCommand;
import java.time.Instant;

public class MemeEmojiValidator {

  public void validateCreate(MemeEmojiPack memeEmojiPack){
    requireNonNull("memeEmojiPack", memeEmojiPack);
    requireNonBlank(MemeEmojiDdbSchema.FIELD_ID, memeEmojiPack.getId());
    requireNonBlank(MemeEmojiDdbSchema.FIELD_OWNER_SUB, memeEmojiPack.getOwnerSub());
    requireNonBlank(MemeEmojiDdbSchema.FIELD_MEME_ID, memeEmojiPack.getMemeId());
    requireNonBlank(MemeEmojiDdbSchema.FIELD_EMOJI_ID, memeEmojiPack.getEmojiId());
    requireNonBlank(MemeEmojiDdbSchema.FIELD_EMOJI_ILLUSTRATOR, memeEmojiPack.getEmojiIllustrator());
    requireNonBlank(MemeEmojiDdbSchema.FIELD_NAME, memeEmojiPack.getName());
    requireNonBlank(MemeEmojiDdbSchema.FIELD_DESCRIPTION, memeEmojiPack.getDescription());
    requireNonBlank(MemeEmojiDdbSchema.FIELD_DETAILS, memeEmojiPack.getDetails());
    requireNonNull(MemeEmojiDdbSchema.FIELD_CREATED_AT, memeEmojiPack.getCreatedAt());
    requireNonNull(MemeEmojiDdbSchema.FIELD_UPDATED_AT, memeEmojiPack.getUpdatedAt());
    requireNonNull(MemeEmojiDdbSchema.FIELD_VER, memeEmojiPack.getVer());
    requireNonNull(MemeEmojiDdbSchema.FIELD_STATUS, memeEmojiPack.getStatus());
    requireNonNull(MemeEmojiDdbSchema.FIELD_TAGS, memeEmojiPack.getTags());
    requireNonNull(MemeEmojiDdbSchema.FIELD_SEARCHABLE, memeEmojiPack.isSearchable());
    requireNonNull(MemeEmojiDdbSchema.FIELD_SEARCH_BOOST_SCORE, memeEmojiPack.getSearchBoostScore());
    requireNonNull(MemeEmojiDdbSchema.FIELD_SALE_START_AT, memeEmojiPack.getSaleStartAt());
    requireNonNull(MemeEmojiDdbSchema.FIELD_SALE_END_AT, memeEmojiPack.getSaleEndAt());
    requireNonNull(MemeEmojiDdbSchema.FIELD_REQUEST_LIMIT, memeEmojiPack.getRequestLimit());
    requirePositive(MemeEmojiDdbSchema.FIELD_VER, memeEmojiPack.getVer());
    requireNonNegative(MemeEmojiDdbSchema.FIELD_SEARCH_BOOST_SCORE, memeEmojiPack.getSearchBoostScore());
    requireNonNegative(MemeEmojiDdbSchema.FIELD_REQUEST_LIMIT, memeEmojiPack.getRequestLimit());
    validateDeletedFields(memeEmojiPack.getDeletedAt(), memeEmojiPack.getIsDeleted());
  }

  public void validateCreate(MemeEmojiPack memeEmojiPack, String catalogOutboxId, String payload) {
    validateCreate(memeEmojiPack);
    requireText("catalogOutboxId", catalogOutboxId);
    requireText("payload", payload);
  }

  public void validateId(String id) {
    requireNonBlank(MemeEmojiDdbSchema.FIELD_ID, id);
  }

  public String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }

  public void validateApproveDraft(ApproveMemeEmojiDraftTxnCommand command, Instant now){
    if (command == null)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "command");
    requireNonNull("now", now);
  }

  public void validateOwnerSub(String ownerSub) {
    requireNonBlank(MemeEmojiDdbSchema.FIELD_OWNER_SUB, ownerSub);
  }

  public void validateEmojiIllustrator(String emojiIllustrator) {
    requireNonBlank(MemeEmojiDdbSchema.FIELD_EMOJI_ILLUSTRATOR, emojiIllustrator);
  }

  public void validateStatus(MemeEmojiPackStatus status) {
    requireNonNull(MemeEmojiDdbSchema.FIELD_STATUS, status);
  }

  public void validateApprove(
      String id,
      MemeEmojiPackStatus fromStatus,
      MemeEmojiPackStatus toStatus,
      Instant now) {
    validateId(id);
    validateStatus(fromStatus);
    validateStatus(toStatus);
    requireNonNull("now", now);
  }

  public void validatePatch(
      String id,
      String ownerSub,
      String name,
      String description,
      Instant now) {
    validateId(id);
    validateOwnerSub(ownerSub);
    requireNonBlank(MemeEmojiDdbSchema.FIELD_NAME, name);
    requireNonBlank(MemeEmojiDdbSchema.FIELD_DESCRIPTION, description);
    requireNonNull("now", now);
  }

  public void validatePatch(PatchMemeEmojiTxnCommand command, Instant now) {
    if (command == null)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "command");
    validatePatch(
        command.getId(),
        command.getOwnerSub(),
        command.getName(),
        command.getDescription(),
        now);
    requireNonNull(MemeEmojiDdbSchema.FIELD_PRICE, command.getPrice());
    requireNonNull(MemeEmojiDdbSchema.FIELD_TAGS, command.getTags());
    requireNonNull(MemeEmojiDdbSchema.FIELD_SEARCHABLE, command.getSearchable());
    requireNonNull(MemeEmojiDdbSchema.FIELD_SALE_START_AT, command.getSaleStartAt());
    requireNonNull(MemeEmojiDdbSchema.FIELD_SALE_END_AT, command.getSaleEndAt());
    requireText("catalogOutboxId", command.getCatalogOutboxId());
    requireText("catalogPayloadToJson", command.getCatalogPayloadToJson());
    requireNonNull("now", now);
  }

  public void validateRejectTxn(RejectMemeEmojiDraftTxnCommand command, Instant now){
    if (command == null)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "command");
    requireNonNull("now", now);
  }

  public void validateApproveFinalTxn(ApproveMemeEmojiFinalTxnCommand command, Instant now) {
    if (command == null)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "command");
    requireNonNull("now", now);
  }

  public void validateRejectFinalTxn(RejectMemeEmojiFinalTxnCommand command, Instant now) {
    if (command == null)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "command");
    requireNonNull("now", now);
  }

  public void validateReject(
      String id,
      MemeEmojiPackStatus fromStatus,
      MemeEmojiPackCancelReason reason,
      Instant now) {
    validateId(id);
    validateStatus(fromStatus);
    requireNonNull(MemeEmojiDdbSchema.FIELD_CANCEL_REASON, reason);
    requireNonNull("now", now);
  }

  public void validateRejectActor(MemeEmojiApprovalActor actor, boolean isDraftStage) {
    requireNonNull("actor", actor);

    if (isDraftStage) {
      if (MemeEmojiApprovalActor.ADMIN.equals(actor)
          || MemeEmojiApprovalActor.ILLUSTRATOR.equals(actor)) {
        return;
      }
      throw new IllegalStateException("Unsupported draft reject actor.");
    }

    if (MemeEmojiApprovalActor.ADMIN.equals(actor) || MemeEmojiApprovalActor.OWNER.equals(actor)) {
      return;
    }
    throw new IllegalStateException("Unsupported final reject actor.");
  }

  public void validateSoftDelete(String id, Instant now) {
    validateId(id);
    requireNonNull("now", now);
  }

  public void validateRestore(String id, Instant now) {
    validateId(id);
    requireNonNull("now", now);
  }

  public void validateRefund(RefundMemeEmojiCommand command, Instant now) {
    requireNonNull("command", command);
    validateId(command.getId());
    requirePositive(MemeEmojiDdbSchema.FIELD_VER, command.getExpectedVer());
    requireNonBlank(MemeEmojiDdbSchema.FIELD_REFUND_REASON, command.getReasonCode());
    MemeEmojiPackRefundReason.fromCode(command.getReasonCode());
    requireNonNull("now", now);
  }

  private void validateDeletedFields(Instant deletedAt, Boolean isDeleted) {
    if (Boolean.TRUE.equals(isDeleted) && deletedAt == null) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.REQUIRED_FIELDS,
          MemeEmojiDdbSchema.FIELD_DELETED_AT + " is required when "
              + MemeEmojiDdbSchema.FIELD_IS_DELETED + " is true.");
    }
    if ((isDeleted == null || Boolean.FALSE.equals(isDeleted)) && deletedAt != null) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.REQUIRED_FIELDS,
          MemeEmojiDdbSchema.FIELD_DELETED_AT + " must be null when "
              + MemeEmojiDdbSchema.FIELD_IS_DELETED + " is false.");
    }
  }

  private void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }

  private void requireNonNull(String fieldName, Object value) {
    if (value == null) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }

  private void requirePositive(String fieldName, Long value) {
    if (value == null || value <= 0L) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.MUST_BE_POSITIVE, fieldName);
    }
  }

  private void requireNonNegative(String fieldName, Long value) {
    if (value == null || value < 0L) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.MUST_BE_POSITIVE, fieldName);
    }
  }

  private void requireNonNegative(String fieldName, Integer value) {
    if (value == null || value < 0) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.MUST_BE_POSITIVE, fieldName);
    }
  }
}
