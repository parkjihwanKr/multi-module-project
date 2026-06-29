package com.memecommerce.emoji.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.app.CreateEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.DeleteEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.GetEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.PatchEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.RefundEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.GetEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.GetEmojiPackSummaryPageRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.RefundEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.ReplacePrimaryEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.response.ApproveEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.CreateEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.GetEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.GetSummarizedEmojiPackResponse;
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

  private final CreateEmojiApplicationServiceV1 createEmojiApplicationService;
  private final GetEmojiApplicationServiceV1 getEmojiApplicationService;
  private final PatchEmojiApplicationServiceV1 patchEmojiApplicationService;
  private final DeleteEmojiApplicationServiceV1 deleteEmojiApplicationService;
  private final RefundEmojiApplicationServiceV1 refundEmojiApplicationService;

  @Override
  public CreateEmojiPackResponse create(CreateEmojiPackRequest request) {
    return createEmojiApplicationService.create(request);
  }

  @Override
  public GetEmojiPackResponse get(GetEmojiPackRequest request){
    return getEmojiApplicationService.get(request);
  }

  @Override
  public PageResult<GetSummarizedEmojiPackResponse> getSummaryPage(
      GetEmojiPackSummaryPageRequest request) {
    return getEmojiApplicationService.getSummaryPage(request);
  }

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
