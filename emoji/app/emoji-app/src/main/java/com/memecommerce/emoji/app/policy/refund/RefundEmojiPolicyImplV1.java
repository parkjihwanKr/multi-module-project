package com.memecommerce.emoji.app.policy.refund;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackRefundReason;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.request.RefundEmojiPackRequest;
import java.util.Set;

public class RefundEmojiPolicyImplV1 implements RefundEmojiPolicy {

  private static final Set<EmojiPackStatus> REFUNDABLE_STATUSES =
      Set.of(
          EmojiPackStatus.ACTIVE,
          EmojiPackStatus.ON_SALE,
          EmojiPackStatus.COMING_SOON,
          EmojiPackStatus.REJECTED);

  @Override
  public void validate(RefundEmojiPackRequest request, EmojiPack before) {
    if (request == null || before == null) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT);
    }

    if (!request.getSub().equals(before.getOwnerSub())) {
      throw new EmojiCustomException(EmojiExceptionCode.UNAUTHORIZED);
    }

    if (before.getIsDeleted()) {
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);
    }

    if (EmojiPackStatus.REFUNDED.equals(before.getStatus())) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, "already refunded");
    }

    if (!REFUNDABLE_STATUSES.contains(before.getStatus())) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          before.getStatus() == null ? "status" : before.getStatus().getCode());
    }

    if (EmojiPackRefundReason.fromCode(request.getReasonCode()) == null) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, "reasonCode");
    }
  }
}
