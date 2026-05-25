package com.memecommerce.memeemoji.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.usecase.request.ConfirmMemeEmojiPaymentRequest;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.DeleteMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.GetMemeEmojiSummaryPageRequest;
import com.memecommerce.memeemoji.usecase.request.PatchMemeEmojiFinalImageRequest;
import com.memecommerce.memeemoji.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.usecase.request.SubmitMemeEmojiFinalsRequest;
import com.memecommerce.memeemoji.usecase.response.ApproveMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.ApproveMemeEmojiFinalResponse;
import com.memecommerce.memeemoji.usecase.response.ConfirmMemeEmojiPaymentResponse;
import com.memecommerce.memeemoji.usecase.response.CreateMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.GetMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.GetMemeEmojiSummaryResponse;
import com.memecommerce.memeemoji.usecase.response.PatchMemeEmojiFinalImageResponse;
import com.memecommerce.memeemoji.usecase.response.PatchMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.RejectMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.RejectMemeEmojiFinalResponse;
import com.memecommerce.memeemoji.usecase.response.SubmitMemeEmojiFinalsResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiApplicationServiceImplV1 implements MemeEmojiApplicationServiceV1 {

  private final ApproveMemeEmojiApplicationServiceV1 approveMemeEmojiApplicationService;
  private final ConfirmMemeEmojiApplicationServiceV1 confirmMemeEmojiApplicationService;
  private final CreateMemeEmojiApplicationServiceV1 createMemeEmojiApplicationService;
  private final DeleteMemeEmojiApplicationServiceV1 deleteMemeEmojiApplicationService;
  private final GetMemeEmojiApplicationServiceV1 getMemeEmojiApplicationService;
  private final PatchMemeEmojiApplicationServiceV1 patchMemeEmojiApplicationService;
  private final RejectMemeEmojiApplicationServiceV1 rejectMemeEmojiApplicationService;
  private final SubmitMemeEmojiApplicationServiceV1 submitMemeEmojiApplicationService;

  @Override
  public CreateMemeEmojiDraftResponse createDraft(CreateMemeEmojiDraftRequest request) {
    return createMemeEmojiApplicationService.createDraft(request);
  }

  @Override
  public ApproveMemeEmojiDraftResponse approveDraft(ApproveMemeEmojiDraftRequest request) {
    return approveMemeEmojiApplicationService.approveDraft(request);
  }

  @Override
  public RejectMemeEmojiDraftResponse rejectDraft(RejectMemeEmojiDraftRequest request) {
    return rejectMemeEmojiApplicationService.rejectDraft(request);
  }

  @Override
  public ConfirmMemeEmojiPaymentResponse confirmPayment(ConfirmMemeEmojiPaymentRequest request) {
    return confirmMemeEmojiApplicationService.confirmPayment(request);
  }

  @Override
  public ApproveMemeEmojiFinalResponse approveFinal(ApproveMemeEmojiFinalRequest request) {
    return approveMemeEmojiApplicationService.approveFinal(request);
  }

  @Override
  public RejectMemeEmojiFinalResponse rejectFinal(RejectMemeEmojiFinalRequest request) {
    return rejectMemeEmojiApplicationService.rejectFinal(request);
  }

  @Override
  public PatchMemeEmojiResponse patch(PatchMemeEmojiRequest request) {
    return patchMemeEmojiApplicationService.patch(request);
  }

  @Override
  public GetMemeEmojiResponse get(GetMemeEmojiRequest request) {
    return getMemeEmojiApplicationService.get(request);
  }

  @Override
  public PageResult<GetMemeEmojiSummaryResponse> getSummaryPage(
      GetMemeEmojiSummaryPageRequest request) {
    return getMemeEmojiApplicationService.getSummaryPage(request);
  }

  @Override
  public void softDeleteOrRestore(DeleteMemeEmojiRequest request) {
    deleteMemeEmojiApplicationService.softDeleteOrRestore(request);
  }

  @Override
  public SubmitMemeEmojiFinalsResponse submitFinals(
      SubmitMemeEmojiFinalsRequest request){
    return submitMemeEmojiApplicationService.submitFinals(request);
  }

  @Override
  public PatchMemeEmojiFinalImageResponse patchFinalImage(
      PatchMemeEmojiFinalImageRequest request) {
    return patchMemeEmojiApplicationService.patchFinalImage(request);
  }
}
