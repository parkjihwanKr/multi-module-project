package com.memecommerce.memeemoji.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;

public interface ApproveMemeEmojiDraftPolicy {
  void validateCanApproveDraft(boolean isAdmin, boolean isIllustrator, MemeEmoji memeEmoji);
}
