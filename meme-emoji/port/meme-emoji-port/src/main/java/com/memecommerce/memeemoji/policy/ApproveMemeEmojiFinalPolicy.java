package com.memecommerce.memeemoji.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;

public interface ApproveMemeEmojiFinalPolicy {
  void validateCanApproveFinal(boolean isAdmin, boolean isOwner, MemeEmoji memeEmoji);
}
