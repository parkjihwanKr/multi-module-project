package com.memecommerce.memeemoji.infra.validator;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import java.time.Instant;

public class MemeEmojiValidator {

  public void validateCreate(MemeEmoji memeEmoji){
    requireNonNull("memeEmoji", memeEmoji);

    requireNonBlank("id", memeEmoji.getId());
    requireNonBlank("ownerSub", memeEmoji.getOwnerSub());
    requireNonBlank("memeId", memeEmoji.getMemeId());
    requireNonBlank("emojiId", memeEmoji.getEmojiId());
    requireNonBlank("name", memeEmoji.getName());
    requireNonBlank("description", memeEmoji.getDescription());
    requireNonBlank("details", memeEmoji.getDetails());

    requireNonNull("createdAt", memeEmoji.getCreatedAt());
    requireNonNull("updatedAt", memeEmoji.getUpdatedAt());
    requireNonNull("ver", memeEmoji.getVer());
    requireNonNull("status", memeEmoji.getStatus());

    requirePositive("ver", memeEmoji.getVer());

    validateDeletedFields(memeEmoji.getDeletedAt(), memeEmoji.getIsDeleted());
  }

  public void validateId(String id) {
    requireNonBlank("id", id);
  }
  public void validateApprove(String id, Instant now){
    validateId(id);
    requireNonNull("now", now);
  }

  public void validateReject(String id, String reason, Instant now){
    requireNonBlank("reason", reason);
    validateApprove(id, now);
  }

  private void validateDeletedFields(Instant deletedAt, Boolean isDeleted){
    if (Boolean.TRUE.equals(isDeleted) && deletedAt == null) {
      throw new IllegalArgumentException("deletedAt is required when isDeleted is true.");
    }

    if ((isDeleted == null || Boolean.FALSE.equals(isDeleted)) && deletedAt != null) {
      throw new IllegalArgumentException("deletedAt must be null when isDeleted is false.");
    }
  }

  private void requireNonBlank(String fieldName, String value){
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " is required.");
    }
  }

  private void requireNonNull(String fieldName, Object value){
    if (value == null) {
      throw new IllegalArgumentException(fieldName + " is required.");
    }
  }

  private void requirePositive(String fieldName, Long value){
    if (value == null || value <= 0L) {
      throw new IllegalArgumentException(fieldName + " must be positive.");
    }
  }
}