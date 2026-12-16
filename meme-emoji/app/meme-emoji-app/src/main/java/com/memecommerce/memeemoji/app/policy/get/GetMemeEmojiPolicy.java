package com.memecommerce.memeemoji.app.policy.get;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;

public interface GetMemeEmojiPolicy {
  void validateCanGet(
      boolean isAdmin,
      boolean isSeller,
      boolean isIllustrator,
      String requesterSub,
      MemeEmojiPack memeEmojiPack);
}
