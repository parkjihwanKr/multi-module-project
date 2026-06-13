package com.memecommerce.memeemoji.port.policy;

import com.memecommerce.memeemoji.port.usecase.request.CreateMemeEmojiDraftRequest;
import java.time.Instant;

public interface CreateMemeEmojiDraftPolicy {
  void validateCanCreateDraft(
      boolean isAdmin,
      boolean isDerivative,
      CreateMemeEmojiDraftRequest request,
      Instant now);
}
