package com.memecommerce.memeemoji.port.app;

import com.memecommerce.memeemoji.port.usecase.request.PatchMemeEmojiFinalImageRequest;
import com.memecommerce.memeemoji.port.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.port.usecase.response.PatchMemeEmojiFinalImageResponse;
import com.memecommerce.memeemoji.port.usecase.response.PatchMemeEmojiResponse;

public interface PatchMemeEmojiApplicationServiceV1 {
  PatchMemeEmojiResponse patch(PatchMemeEmojiRequest request);
  PatchMemeEmojiFinalImageResponse patchFinalImage(
      PatchMemeEmojiFinalImageRequest request);
}
