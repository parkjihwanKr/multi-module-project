package com.memecommerce.memeemoji.contract.app;

import com.memecommerce.memeemoji.contract.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.contract.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.contract.usecase.request.ApproveMemeEmojiRequesterFinalRequest;
import com.memecommerce.memeemoji.contract.usecase.response.ApproveMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.contract.usecase.response.ApproveMemeEmojiFinalResponse;

public interface ApproveMemeEmojiApplicationServiceV1 {
  ApproveMemeEmojiDraftResponse approveDraft(ApproveMemeEmojiDraftRequest request);
  ApproveMemeEmojiFinalResponse approveFinalByRequester(ApproveMemeEmojiRequesterFinalRequest request);
  ApproveMemeEmojiFinalResponse approveFinalByAdmin(ApproveMemeEmojiFinalRequest request);
}
