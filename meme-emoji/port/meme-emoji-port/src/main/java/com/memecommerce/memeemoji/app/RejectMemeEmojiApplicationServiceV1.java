package com.memecommerce.memeemoji.app;

import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.usecase.response.RejectMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.RejectMemeEmojiFinalResponse;

public interface RejectMemeEmojiApplicationServiceV1 {
  RejectMemeEmojiDraftResponse rejectDraft(RejectMemeEmojiDraftRequest request);
  RejectMemeEmojiFinalResponse rejectFinal(RejectMemeEmojiFinalRequest request);
}
