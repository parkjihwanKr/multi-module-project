package com.memecommerce.memeemoji.app.policy.create;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;

public interface CreateMemeEmojiPolicy {
  void validateCanCreate(
      boolean isIllustrator,
      boolean isEmojiIllustrator,
      boolean isDeleted,
      MemeEmojiPackStatus status,
      int requestLimit);
}
