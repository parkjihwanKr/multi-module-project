package com.memecommerce.memeemoji.port.policy;

public interface CreateMemeEmojiDraftPolicy {
  void validateCanCreateDraft(boolean isAdmin, boolean isDerivative);
}
