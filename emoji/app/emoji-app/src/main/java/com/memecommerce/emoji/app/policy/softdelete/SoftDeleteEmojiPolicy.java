package com.memecommerce.emoji.app.policy.softdelete;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;

public interface SoftDeleteEmojiPolicy {
  void validate(SoftDeleteEmojiPackRequest request, EmojiPack before);
}
