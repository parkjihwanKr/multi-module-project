package com.memecommerce.memeemoji.app.policy.patch;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;

public interface PatchMemeEmojiPolicy {
  void validateCanPatch(boolean isOwner, MemeEmojiPackStatus status);
}
