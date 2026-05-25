package com.memecommerce.memeemoji.port.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;

public interface GetMemeEmojiPolicy {
  void validateCanGet(boolean isAdmin, boolean isSeller, String requesterSub, MemeEmojiPack memeEmojiPack);
}
