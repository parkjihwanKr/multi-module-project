package com.memecommerce.memeemoji.app.policy.refund;

import com.memecommerce.memeemoji.contract.usecase.request.RefundMemeEmojiRequest;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;

public interface RefundMemeEmojiPolicy {
  void validateCanRefund(RefundMemeEmojiRequest request, MemeEmojiPack memeEmojiPack);
}
