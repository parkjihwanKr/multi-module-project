package com.memecommerce.memeemoji.contract.app;

import com.memecommerce.memeemoji.contract.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.contract.usecase.request.RejectMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.contract.usecase.response.RejectMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.contract.usecase.response.RejectMemeEmojiFinalResponse;

public interface RejectMemeEmojiApplicationServiceV1 {
  RejectMemeEmojiDraftResponse rejectDraft(RejectMemeEmojiDraftRequest request);
  RejectMemeEmojiFinalResponse rejectFinal(RejectMemeEmojiFinalRequest request);
}
