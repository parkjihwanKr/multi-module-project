package com.memecommerce.memeemoji.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.port.app.ApproveMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.app.ConfirmMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.app.CreateMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.app.DeleteMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.app.GetMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.app.PatchMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.app.RejectMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.app.SubmitMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.port.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.port.usecase.request.ConfirmMemeEmojiPaymentRequest;
import com.memecommerce.memeemoji.port.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.port.usecase.request.DeleteMemeEmojiRequest;
import com.memecommerce.memeemoji.port.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.port.usecase.request.GetMemeEmojiSummaryPageRequest;
import com.memecommerce.memeemoji.port.usecase.request.PatchMemeEmojiFinalImageRequest;
import com.memecommerce.memeemoji.port.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.port.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.port.usecase.request.RejectMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.port.usecase.request.SubmitMemeEmojiFinalsRequest;
import com.memecommerce.memeemoji.port.usecase.response.ApproveMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.port.usecase.response.ApproveMemeEmojiFinalResponse;
import com.memecommerce.memeemoji.port.usecase.response.ConfirmMemeEmojiPaymentResponse;
import com.memecommerce.memeemoji.port.usecase.response.CreateMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.port.usecase.response.GetMemeEmojiResponse;
import com.memecommerce.memeemoji.port.usecase.response.GetMemeEmojiSummaryResponse;
import com.memecommerce.memeemoji.port.usecase.response.PatchMemeEmojiFinalImageResponse;
import com.memecommerce.memeemoji.port.usecase.response.PatchMemeEmojiResponse;
import com.memecommerce.memeemoji.port.usecase.response.RejectMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.port.usecase.response.RejectMemeEmojiFinalResponse;
import com.memecommerce.memeemoji.port.usecase.response.SubmitMemeEmojiFinalsResponse;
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

  @Deprecated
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
