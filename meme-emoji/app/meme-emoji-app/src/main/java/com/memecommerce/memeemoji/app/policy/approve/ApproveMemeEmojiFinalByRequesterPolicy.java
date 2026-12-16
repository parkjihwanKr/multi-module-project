package com.memecommerce.memeemoji.app.policy.approve;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;

public interface ApproveMemeEmojiFinalByRequesterPolicy {
  void validateCanApproveFinal(MemeEmojiPack memeEmojiPack, boolean isOwner);
}
