package com.memecommerce.emoji.app.policy.get;

import com.memecommerce.emoji.domain.entity.EmojiPack;

public interface GetEmojiPolicy {
  void validate(EmojiPack emojiPack, String requesterSub, String requesterRole);
}
