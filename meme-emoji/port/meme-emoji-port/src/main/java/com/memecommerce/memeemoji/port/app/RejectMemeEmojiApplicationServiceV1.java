package com.memecommerce.memeemoji.port.app;

import com.memecommerce.memeemoji.port.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.port.usecase.request.RejectMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.port.usecase.response.RejectMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.port.usecase.response.RejectMemeEmojiFinalResponse;

public interface RejectMemeEmojiApplicationServiceV1 {
  RejectMemeEmojiDraftResponse rejectDraft(RejectMemeEmojiDraftRequest request);
  RejectMemeEmojiFinalResponse rejectFinal(RejectMemeEmojiFinalRequest request);
}
