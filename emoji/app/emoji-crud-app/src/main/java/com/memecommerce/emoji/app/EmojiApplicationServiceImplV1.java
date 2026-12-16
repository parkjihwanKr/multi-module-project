package com.memecommerce.emoji.app;

import com.memecommerce.emoji.port.app.DeleteEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.PatchEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.RefundEmojiApplicationServiceV1;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class EmojiApplicationServiceImplV1 implements EmojiApplicationServiceV1 {

  private final PatchEmojiApplicationServiceV1 patchEmojiApplicationService;
  private final DeleteEmojiApplicationServiceV1 deleteEmojiApplicationService;
  private final RefundEmojiApplicationServiceV1 refundEmojiApplicationService;

  @Override
  public PatchEmojiResponse patch(PatchEmojiPackRequest request) {
    return patchEmojiApplicationService.patch(request);
  }

  @Override
  public ApproveEmojiPackResponse approve(ApproveEmojiPackRequest request) {
    return patchEmojiApplicationService.approve(request);
  }

  @Override
  public SoftDeleteEmojiPackResponse softDelete(SoftDeleteEmojiPackRequest request) {
    return deleteEmojiApplicationService.softDelete(request);
  }

  @Override
  public PatchEmojiImageResponse patchImage(PatchEmojiImageFileRequest request) {
    return patchEmojiApplicationService.patchImage(request);
  }

  @Override
  public ReplacePrimaryEmojiImageResponse replacePrimaryImage(
      ReplacePrimaryEmojiImageRequest request) {
    return patchEmojiApplicationService.replacePrimaryImage(request);
  }

  @Override
  public RefundEmojiPackResponse refund(RefundEmojiPackRequest request) {
    return refundEmojiApplicationService.refund(request);
  }
}
