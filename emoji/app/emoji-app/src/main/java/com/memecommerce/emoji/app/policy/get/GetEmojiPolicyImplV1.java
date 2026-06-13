package com.memecommerce.emoji.app.policy.get;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;

public class GetEmojiPolicyImplV1 implements GetEmojiPolicy {
  private static final String ADMIN = "ADMIN";
  private static final String ROLE_PREFIX = "ROLE_";

  @Override
  public void validate(EmojiPack emojiPack, String requesterSub, String requesterRole) {
    if (emojiPack.getStatus().equals(EmojiPackStatus.REVIEW_PENDING)) {
      throw new EmojiCustomException(EmojiExceptionCode.PENDING_STATUS);
    }
    if (emojiPack.getStatus().equals(EmojiPackStatus.REJECTED)
        && !canReadRejected(emojiPack, requesterSub, requesterRole)) {
      throw new EmojiCustomException(EmojiExceptionCode.UNAUTHORIZED);
    }
    if (emojiPack.getIsDeleted()) {
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);
    }
  }

  private boolean canReadRejected(
      EmojiPack emojiPack, String requesterSub, String requesterRole) {
    return isAdmin(requesterRole)
        || (requesterSub != null && requesterSub.equals(emojiPack.getOwnerSub()));
  }

  private boolean isAdmin(String role) {
    return ADMIN.equals(normalizeRole(role));
  }

  private String normalizeRole(String role) {
    if (role == null || role.isBlank()) return null;

    String normalized = role.trim().toUpperCase();
    if (normalized.startsWith(ROLE_PREFIX)) {
      return normalized.substring(ROLE_PREFIX.length());
    }
    return normalized;
  }
}
