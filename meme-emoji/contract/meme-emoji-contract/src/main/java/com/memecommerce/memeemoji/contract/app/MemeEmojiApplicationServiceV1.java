package com.memecommerce.memeemoji.contract.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.contract.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.contract.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.contract.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.contract.usecase.request.DeleteMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.request.GetMemeEmojiSummaryPageRequest;
import com.memecommerce.memeemoji.contract.usecase.request.PatchMemeEmojiFinalImageRequest;
import com.memecommerce.memeemoji.contract.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.request.RefundMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.contract.usecase.request.RejectMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.contract.usecase.request.SubmitMemeEmojiFinalsRequest;
import com.memecommerce.memeemoji.contract.usecase.response.ApproveMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.contract.usecase.response.ApproveMemeEmojiFinalResponse;
import com.memecommerce.memeemoji.contract.usecase.response.CreateMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.contract.usecase.response.GetMemeEmojiResponse;
import com.memecommerce.memeemoji.contract.usecase.response.GetMemeEmojiSummaryResponse;
import com.memecommerce.memeemoji.contract.usecase.response.PatchMemeEmojiFinalImageResponse;
import com.memecommerce.memeemoji.contract.usecase.response.PatchMemeEmojiResponse;
import com.memecommerce.memeemoji.contract.usecase.response.RefundMemeEmojiResponse;
import com.memecommerce.memeemoji.contract.usecase.response.RejectMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.contract.usecase.response.RejectMemeEmojiFinalResponse;
import com.memecommerce.memeemoji.contract.usecase.response.SubmitMemeEmojiFinalsResponse;

public interface MemeEmojiApplicationServiceV1 {
  CreateMemeEmojiDraftResponse createDraft(CreateMemeEmojiDraftRequest request);
  SubmitMemeEmojiFinalsResponse submitFinals(SubmitMemeEmojiFinalsRequest request);
  PatchMemeEmojiResponse patch(PatchMemeEmojiRequest request);
  ApproveMemeEmojiDraftResponse approveDraft(ApproveMemeEmojiDraftRequest request);
  RejectMemeEmojiDraftResponse rejectDraft(RejectMemeEmojiDraftRequest request);
  ApproveMemeEmojiFinalResponse approveFinal(ApproveMemeEmojiFinalRequest request);
  RejectMemeEmojiFinalResponse rejectFinal(RejectMemeEmojiFinalRequest request);
  GetMemeEmojiResponse get(GetMemeEmojiRequest request);
  PageResult<GetMemeEmojiSummaryResponse> getSummaryPage(
      GetMemeEmojiSummaryPageRequest request);
  void softDeleteOrRestore(DeleteMemeEmojiRequest request);
  PatchMemeEmojiFinalImageResponse patchFinalImage(
      PatchMemeEmojiFinalImageRequest request);
  RefundMemeEmojiResponse refund(RefundMemeEmojiRequest request);
}
