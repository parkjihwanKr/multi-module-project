package com.memecommerce.memeemoji.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;

public interface CreateMemeEmojiPolicy {
  void validateCanCreate(
      boolean isIllustrator,
      boolean isEmojiIllustrator,
      boolean isDeleted,
      MemeEmojiStatus status);
}
