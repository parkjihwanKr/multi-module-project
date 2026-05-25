package com.memecommerce.memeemoji.port.policy;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.math.BigDecimal;

public interface ConfirmPaymentPolicy {
  void validate(
      boolean memeEmojiIsDeleted, MemeEmojiPackStatus memeEmojiPackStatus,
      BigDecimal memeEmojiAmount, Long requestAmount);
}
