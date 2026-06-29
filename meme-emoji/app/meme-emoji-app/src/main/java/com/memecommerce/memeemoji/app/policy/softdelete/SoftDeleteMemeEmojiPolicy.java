package com.memecommerce.memeemoji.app.policy.softdelete;

public interface SoftDeleteMemeEmojiPolicy {
  void validateCanSoftDelete(boolean isOwner, boolean allowDeleted);
}
