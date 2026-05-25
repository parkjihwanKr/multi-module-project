package com.memecommerce.memeemoji.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.usecase.request.ConfirmMemeEmojiPaymentRequest;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.PatchMemeEmojiFinalImageRequest;
import com.memecommerce.memeemoji.usecase.request.SubmitMemeEmojiFinalsRequest;
import com.memecommerce.memeemoji.usecase.request.DeleteMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.GetMemeEmojiSummaryPageRequest;
import com.memecommerce.memeemoji.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.usecase.response.ApproveMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.ApproveMemeEmojiFinalResponse;
import com.memecommerce.memeemoji.usecase.response.ConfirmMemeEmojiPaymentResponse;
import com.memecommerce.memeemoji.usecase.response.CreateMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.PatchMemeEmojiFinalImageResponse;
import com.memecommerce.memeemoji.usecase.response.SubmitMemeEmojiFinalsResponse;
import com.memecommerce.memeemoji.usecase.response.GetMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.GetMemeEmojiSummaryResponse;
import com.memecommerce.memeemoji.usecase.response.PatchMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.RejectMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.RejectMemeEmojiFinalResponse;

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
