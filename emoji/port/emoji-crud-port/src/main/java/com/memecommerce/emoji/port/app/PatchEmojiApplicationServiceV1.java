package com.memecommerce.emoji.port.app;

import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.ReplacePrimaryEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.response.ApproveEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiImageResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.ReplacePrimaryEmojiImageResponse;

public interface PatchEmojiApplicationServiceV1 {
  PatchEmojiResponse patch(PatchEmojiPackRequest request);
  ApproveEmojiPackResponse approve(ApproveEmojiPackRequest request);
  PatchEmojiImageResponse patchImage(PatchEmojiImageFileRequest request);
  ReplacePrimaryEmojiImageResponse replacePrimaryImage(
      ReplacePrimaryEmojiImageRequest request);
}
