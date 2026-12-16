package com.memecommerce.emoji.port.app;

import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.RefundEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.ReplacePrimaryEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.response.ApproveEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiImageResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.RefundEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.ReplacePrimaryEmojiImageResponse;
import com.memecommerce.emoji.port.usecase.response.SoftDeleteEmojiPackResponse;

public interface EmojiApplicationServiceV1 {
  PatchEmojiResponse patch(PatchEmojiPackRequest request);
  ApproveEmojiPackResponse approve(ApproveEmojiPackRequest request);
  SoftDeleteEmojiPackResponse softDelete(SoftDeleteEmojiPackRequest request);
  PatchEmojiImageResponse patchImage(PatchEmojiImageFileRequest request);
  ReplacePrimaryEmojiImageResponse replacePrimaryImage(
      ReplacePrimaryEmojiImageRequest request);
  RefundEmojiPackResponse refund(RefundEmojiPackRequest request);
}
