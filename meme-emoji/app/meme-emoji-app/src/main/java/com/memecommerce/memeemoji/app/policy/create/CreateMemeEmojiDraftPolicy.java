package com.memecommerce.memeemoji.app.policy.create;

import com.memecommerce.memeemoji.contract.usecase.request.CreateMemeEmojiDraftRequest;
import java.time.Instant;

public interface CreateMemeEmojiDraftPolicy {
  void validateCanCreateDraft(
      boolean isAdmin,
      boolean isDerivative,
      CreateMemeEmojiDraftRequest request,
      Instant now);
}
