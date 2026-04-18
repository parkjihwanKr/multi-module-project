package com.memecommerce.memeemoji.policy;

public interface CreateMemeEmojiDraftPolicy {
  void validateCanCreateDraft(boolean isAdmin, boolean isDerivative);
}
