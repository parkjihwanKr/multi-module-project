package com.memecommerce.memeemoji.port.app;

import com.memecommerce.memeemoji.port.usecase.request.ConfirmMemeEmojiPaymentRequest;
import com.memecommerce.memeemoji.port.usecase.response.ConfirmMemeEmojiPaymentResponse;

public interface ConfirmMemeEmojiApplicationServiceV1 {
  ConfirmMemeEmojiPaymentResponse confirmPayment(ConfirmMemeEmojiPaymentRequest request);
}
