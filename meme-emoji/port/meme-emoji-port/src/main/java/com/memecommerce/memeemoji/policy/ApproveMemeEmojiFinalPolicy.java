package com.memecommerce.memeemoji.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;

public interface ApproveMemeEmojiFinalPolicy {
  void validateCanApproveFinal(boolean isAdmin, boolean isOwner, MemeEmojiPack memeEmojiPack);
}
