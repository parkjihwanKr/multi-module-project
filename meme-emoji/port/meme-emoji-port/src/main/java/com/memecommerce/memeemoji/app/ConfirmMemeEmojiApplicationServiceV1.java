package com.memecommerce.memeemoji.app;

import com.memecommerce.memeemoji.usecase.request.ConfirmMemeEmojiPaymentRequest;
import com.memecommerce.memeemoji.usecase.response.ConfirmMemeEmojiPaymentResponse;

public interface ConfirmMemeEmojiApplicationServiceV1 {
  ConfirmMemeEmojiPaymentResponse confirmPayment(ConfirmMemeEmojiPaymentRequest request);
}
