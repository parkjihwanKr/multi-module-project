package com.memecommerce.memeemoji.infra.validator;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCancelReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants;
import java.time.Instant;

public class MemeEmojiValidator {

  public void validateCreate(MemeEmojiPack memeEmojiPack) {
    requireNonNull("memeEmojiPack", memeEmojiPack);
    requireNonBlank(MemeEmojiDdbConstants.FIELD_ID, memeEmojiPack.getId());
    requireNonBlank(MemeEmojiDdbConstants.FIELD_OWNER_SUB, memeEmojiPack.getOwnerSub());
    requireNonBlank(MemeEmojiDdbConstants.FIELD_MEME_ID, memeEmojiPack.getMemeId());
    requireNonBlank(MemeEmojiDdbConstants.FIELD_EMOJI_ID, memeEmojiPack.getEmojiId());
    requireNonBlank(MemeEmojiDdbConstants.FIELD_EMOJI_ILLUSTRATOR, memeEmojiPack.getEmojiIllustrator());
    requireNonBlank(MemeEmojiDdbConstants.FIELD_NAME, memeEmojiPack.getName());
    requireNonBlank(MemeEmojiDdbConstants.FIELD_DESCRIPTION, memeEmojiPack.getDescription());
    requireNonBlank(MemeEmojiDdbConstants.FIELD_DETAILS, memeEmojiPack.getDetails());
    requireNonNull(MemeEmojiDdbConstants.FIELD_CREATED_AT, memeEmojiPack.getCreatedAt());
    requireNonNull(MemeEmojiDdbConstants.FIELD_UPDATED_AT, memeEmojiPack.getUpdatedAt());
    requireNonNull(MemeEmojiDdbConstants.FIELD_VER, memeEmojiPack.getVer());
    requireNonNull(MemeEmojiDdbConstants.FIELD_STATUS, memeEmojiPack.getStatus());
    requirePositive(MemeEmojiDdbConstants.FIELD_VER, memeEmojiPack.getVer());
    validateDeletedFields(memeEmojiPack.getDeletedAt(), memeEmojiPack.getIsDeleted());
  }

  public void validateId(String id) {
    requireNonBlank(MemeEmojiDdbConstants.FIELD_ID, id);
  }

  public void validateOwnerSub(String ownerSub) {
    requireNonBlank(MemeEmojiDdbConstants.FIELD_OWNER_SUB, ownerSub);
  }

  public void validateEmojiIllustrator(String emojiIllustrator) {
    requireNonBlank(MemeEmojiDdbConstants.FIELD_EMOJI_ILLUSTRATOR, emojiIllustrator);
  }

  public void validateStatus(MemeEmojiPackStatus status) {
    requireNonNull(MemeEmojiDdbConstants.FIELD_STATUS, status);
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
    requireNonBlank(MemeEmojiDdbConstants.FIELD_NAME, name);
    requireNonBlank(MemeEmojiDdbConstants.FIELD_DESCRIPTION, description);
    requireNonNull("now", now);
  }

  public void validateReject(
      String id,
      MemeEmojiPackStatus fromStatus,
      MemeEmojiPackCancelReason reason,
      Instant now) {
    validateId(id);
    validateStatus(fromStatus);
    requireNonNull(MemeEmojiDdbConstants.FIELD_REASON, reason);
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

  private void validateDeletedFields(Instant deletedAt, Boolean isDeleted) {
    if (Boolean.TRUE.equals(isDeleted) && deletedAt == null) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.REQUIRED_FIELDS,
          MemeEmojiDdbConstants.FIELD_DELETED_AT + " is required when "
              + MemeEmojiDdbConstants.FIELD_IS_DELETED + " is true.");
    }
    if ((isDeleted == null || Boolean.FALSE.equals(isDeleted)) && deletedAt != null) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.REQUIRED_FIELDS,
          MemeEmojiDdbConstants.FIELD_DELETED_AT + " must be null when "
              + MemeEmojiDdbConstants.FIELD_IS_DELETED + " is false.");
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
}
