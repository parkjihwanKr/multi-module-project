package com.memecommerce.memeemoji.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;

public interface RejectMemeEmojiFinalPolicy {
  void validateCanRejectFinal(boolean isAdmin, boolean isOwner, MemeEmoji memeEmoji);
}
