package com.memecommerce.memeemoji.port.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;

public interface CreateMemeEmojiPolicy {
  void validateCanCreate(
      boolean isIllustrator,
      boolean isEmojiIllustrator,
      boolean isDeleted,
      MemeEmojiPackStatus status,
      int requestLimit);
}
