package com.memecommerce.emoji.port.app;

import com.memecommerce.emoji.port.usecase.request.RefundEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.response.RefundEmojiPackResponse;

public interface RefundEmojiApplicationServiceV1 {
  RefundEmojiPackResponse refund(RefundEmojiPackRequest request);
}
