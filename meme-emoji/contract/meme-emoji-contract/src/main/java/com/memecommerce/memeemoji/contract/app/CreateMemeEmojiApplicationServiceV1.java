package com.memecommerce.memeemoji.contract.app;

import com.memecommerce.memeemoji.contract.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.contract.usecase.response.CreateMemeEmojiDraftResponse;

public interface CreateMemeEmojiApplicationServiceV1 {
  CreateMemeEmojiDraftResponse createDraft(CreateMemeEmojiDraftRequest request);
}
