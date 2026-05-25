package com.memecommerce.memeemoji.port.app;

import com.memecommerce.memeemoji.port.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.port.usecase.response.CreateMemeEmojiDraftResponse;

public interface CreateMemeEmojiApplicationServiceV1 {
  CreateMemeEmojiDraftResponse createDraft(CreateMemeEmojiDraftRequest request);
}
