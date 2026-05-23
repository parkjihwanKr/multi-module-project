package com.memecommerce.memeemoji.app;

import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.usecase.response.ApproveMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.ApproveMemeEmojiFinalResponse;

public interface ApproveMemeEmojiApplicationServiceV1 {
  ApproveMemeEmojiDraftResponse approveDraft(ApproveMemeEmojiDraftRequest request);
  ApproveMemeEmojiFinalResponse approveFinal(ApproveMemeEmojiFinalRequest request);
}
