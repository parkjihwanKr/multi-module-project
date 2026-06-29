package com.memecommerce.memeemoji.contract.app;

import com.memecommerce.memeemoji.contract.usecase.request.RefundMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.response.RefundMemeEmojiResponse;

public interface RefundMemeEmojiApplicationServiceV1 {
  RefundMemeEmojiResponse refund(RefundMemeEmojiRequest request);
}
