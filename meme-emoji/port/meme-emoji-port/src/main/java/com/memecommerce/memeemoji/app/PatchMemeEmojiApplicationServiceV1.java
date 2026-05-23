package com.memecommerce.memeemoji.app;

import com.memecommerce.memeemoji.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.response.PatchMemeEmojiResponse;

public interface PatchMemeEmojiApplicationServiceV1 {
  PatchMemeEmojiResponse patch(PatchMemeEmojiRequest request);
}
