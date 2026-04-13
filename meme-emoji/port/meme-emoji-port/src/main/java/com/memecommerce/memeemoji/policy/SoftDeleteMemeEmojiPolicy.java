package com.memecommerce.memeemoji.policy;

public interface SoftDeleteMemeEmojiPolicy {
  void validateCanSoftDelete(boolean isOwner, boolean allowDeleted);
}
