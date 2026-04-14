package com.memecommerce.memeemoji.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;

public interface PatchMemeEmojiPolicy {
  void validateCanPatch(boolean isOwner, boolean isDeleted, MemeEmojiStatus status);
}
