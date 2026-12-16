package com.memecommerce.emoji.app.policy.refund;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.request.RefundEmojiPackRequest;

public interface RefundEmojiPolicy {
  void validate(RefundEmojiPackRequest request, EmojiPack before);
}
