package com.memecommerce.emoji.port.app;

import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.response.SoftDeleteEmojiPackResponse;

public interface DeleteEmojiApplicationServiceV1 {
  SoftDeleteEmojiPackResponse softDelete(SoftDeleteEmojiPackRequest request);
}
