package com.memecommerce.memeemoji.app;

import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.response.CreateMemeEmojiResponse;

public interface MemeEmojiApplicationServiceV1 {
  CreateMemeEmojiResponse create(CreateMemeEmojiRequest request);
}
