package com.memecommerce.memeemoji.app.policy.reject;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;

public interface RejectMemeEmojiDraftPolicy {
  void validateCanRejectDraft(boolean isAdmin, boolean isIllustrator, MemeEmojiPack memeEmojiPack);
}
