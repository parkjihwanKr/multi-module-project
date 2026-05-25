package com.memecommerce.memeemoji.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.port.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.port.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.port.usecase.request.ConfirmMemeEmojiPaymentRequest;
import com.memecommerce.memeemoji.port.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.port.usecase.request.PatchMemeEmojiFinalImageRequest;
import com.memecommerce.memeemoji.port.usecase.request.SubmitMemeEmojiFinalsRequest;
import com.memecommerce.memeemoji.port.usecase.request.DeleteMemeEmojiRequest;
import com.memecommerce.memeemoji.port.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.port.usecase.request.GetMemeEmojiSummaryPageRequest;
import com.memecommerce.memeemoji.port.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.port.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.port.usecase.request.RejectMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.port.usecase.response.ApproveMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.port.usecase.response.ApproveMemeEmojiFinalResponse;
import com.memecommerce.memeemoji.port.usecase.response.ConfirmMemeEmojiPaymentResponse;
import com.memecommerce.memeemoji.port.usecase.response.CreateMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.port.usecase.response.PatchMemeEmojiFinalImageResponse;
import com.memecommerce.memeemoji.port.usecase.response.SubmitMemeEmojiFinalsResponse;
import com.memecommerce.memeemoji.port.usecase.response.GetMemeEmojiResponse;
import com.memecommerce.memeemoji.port.usecase.response.GetMemeEmojiSummaryResponse;
import com.memecommerce.memeemoji.port.usecase.response.PatchMemeEmojiResponse;
import com.memecommerce.memeemoji.port.usecase.response.RejectMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.port.usecase.response.RejectMemeEmojiFinalResponse;

public interface MemeEmojiApplicationServiceV1 {
  CreateMemeEmojiDraftResponse createDraft(CreateMemeEmojiDraftRequest request);
  SubmitMemeEmojiFinalsResponse submitFinals(SubmitMemeEmojiFinalsRequest request);
  PatchMemeEmojiResponse patch(PatchMemeEmojiRequest request);
  ApproveMemeEmojiDraftResponse approveDraft(ApproveMemeEmojiDraftRequest request);
  RejectMemeEmojiDraftResponse rejectDraft(RejectMemeEmojiDraftRequest request);
  ApproveMemeEmojiFinalResponse approveFinal(ApproveMemeEmojiFinalRequest request);
  RejectMemeEmojiFinalResponse rejectFinal(RejectMemeEmojiFinalRequest request);
  ConfirmMemeEmojiPaymentResponse confirmPayment(ConfirmMemeEmojiPaymentRequest request);
  GetMemeEmojiResponse get(GetMemeEmojiRequest request);
  PageResult<GetMemeEmojiSummaryResponse> getSummaryPage(
      GetMemeEmojiSummaryPageRequest request);
  void softDeleteOrRestore(DeleteMemeEmojiRequest request);
  PatchMemeEmojiFinalImageResponse patchFinalImage(
      PatchMemeEmojiFinalImageRequest request);
}
