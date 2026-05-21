package com.memecommerce.emoji.port.app;

import com.memecommerce.emoji.port.usecase.request.CreateEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.response.CreateEmojiPackResponse;

public interface CreateEmojiApplicationServiceV1 {
  CreateEmojiPackResponse create(CreateEmojiPackRequest request);
}
