package com.memecommerce.memeemoji.contract.app;

import com.memecommerce.memeemoji.contract.usecase.request.PatchMemeEmojiFinalImageRequest;
import com.memecommerce.memeemoji.contract.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.response.PatchMemeEmojiFinalImageResponse;
import com.memecommerce.memeemoji.contract.usecase.response.PatchMemeEmojiResponse;

public interface PatchMemeEmojiApplicationServiceV1 {
  PatchMemeEmojiResponse patch(PatchMemeEmojiRequest request);
  PatchMemeEmojiFinalImageResponse patchFinalImage(
      PatchMemeEmojiFinalImageRequest request);
}
