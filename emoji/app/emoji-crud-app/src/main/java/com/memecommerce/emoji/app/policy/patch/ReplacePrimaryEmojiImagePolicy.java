package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.request.ReplacePrimaryEmojiImageRequest;

public interface ReplacePrimaryEmojiImagePolicy {
  void validate(ReplacePrimaryEmojiImageRequest request, EmojiPack before);
}
