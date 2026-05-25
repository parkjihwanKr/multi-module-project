package com.memecommerce.memeemoji.port.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;

public interface PatchMemeEmojiPolicy {
  void validateCanPatch(boolean isOwner, boolean isDeleted, MemeEmojiPackStatus status);
}
