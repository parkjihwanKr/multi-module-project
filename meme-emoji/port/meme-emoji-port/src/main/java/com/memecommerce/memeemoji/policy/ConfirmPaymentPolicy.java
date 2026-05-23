package com.memecommerce.memeemoji.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import java.math.BigDecimal;

public interface ConfirmPaymentPolicy {
  void validate(
      boolean memeEmojiIsDeleted, MemeEmojiStatus memeEmojiStatus,
      BigDecimal memeEmojiAmount, Long requestAmount);
}
