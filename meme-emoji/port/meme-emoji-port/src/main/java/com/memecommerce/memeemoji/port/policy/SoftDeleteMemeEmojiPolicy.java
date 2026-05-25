package com.memecommerce.memeemoji.port.policy;

public interface SoftDeleteMemeEmojiPolicy {
  void validateCanSoftDelete(boolean isOwner, boolean allowDeleted);
}
