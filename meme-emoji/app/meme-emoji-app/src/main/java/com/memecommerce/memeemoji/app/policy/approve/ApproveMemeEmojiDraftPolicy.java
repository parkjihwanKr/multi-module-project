package com.memecommerce.memeemoji.app.policy.approve;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;

public interface ApproveMemeEmojiDraftPolicy {
  void validateCanApproveDraft(boolean isAdmin, boolean isIllustrator, MemeEmojiPack memeEmojiPack);
}
