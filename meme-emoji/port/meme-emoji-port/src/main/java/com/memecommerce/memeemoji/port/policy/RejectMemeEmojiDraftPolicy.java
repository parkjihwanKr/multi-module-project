package com.memecommerce.memeemoji.port.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;

public interface RejectMemeEmojiDraftPolicy {
  void validateCanRejectDraft(boolean isAdmin, boolean isIllustrator, MemeEmojiPack memeEmojiPack);
}
