package com.memecommerce.memeemoji.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;

public interface GetMemeEmojiPolicy {
  void validateCanGet(
      boolean isAdmin,
      boolean isSeller,
      String requesterSub,
      MemeEmoji memeEmoji
  );
}