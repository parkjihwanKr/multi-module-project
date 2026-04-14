package com.memecommerce.memeemoji.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;

public interface RejectMemeEmojiDraftPolicy {
  void validateCanRejectDraft(boolean isAdmin, boolean isIllustrator, MemeEmoji memeEmoji);
}
