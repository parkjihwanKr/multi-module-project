package com.memecommerce.memeemoji.port.app;

import com.memecommerce.memeemoji.port.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.port.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.port.usecase.response.ApproveMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.port.usecase.response.ApproveMemeEmojiFinalResponse;

public interface ApproveMemeEmojiApplicationServiceV1 {
  ApproveMemeEmojiDraftResponse approveDraft(ApproveMemeEmojiDraftRequest request);
  ApproveMemeEmojiFinalResponse approveFinal(ApproveMemeEmojiFinalRequest request);
}
