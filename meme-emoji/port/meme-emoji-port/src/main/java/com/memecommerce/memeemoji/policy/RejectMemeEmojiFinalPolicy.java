package com.memecommerce.memeemoji.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;

public interface RejectMemeEmojiFinalPolicy {
  void validateCanRejectFinal(boolean isAdmin, boolean isOwner, MemeEmojiPack memeEmojiPack);
}
