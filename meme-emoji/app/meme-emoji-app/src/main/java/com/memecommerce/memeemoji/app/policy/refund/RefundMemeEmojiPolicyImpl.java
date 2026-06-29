package com.memecommerce.memeemoji.app.policy.refund;

import com.memecommerce.memeemoji.contract.usecase.request.RefundMemeEmojiRequest;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackRefundReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import java.util.Set;

public class RefundMemeEmojiPolicyImpl implements RefundMemeEmojiPolicy {

  private static final Set<MemeEmojiPackStatus> REFUNDABLE_STATUSES =
      Set.of(
          MemeEmojiPackStatus.PAYMENT_CONFIRMED,
          MemeEmojiPackStatus.FINAL_PENDING,
          MemeEmojiPackStatus.FINAL_ADMIN_APPROVED,
          MemeEmojiPackStatus.FINAL_OWNER_APPROVED,
          MemeEmojiPackStatus.FINAL_REJECTED);

  @Override
  public void validateCanRefund(RefundMemeEmojiRequest request, MemeEmojiPack memeEmojiPack) {
    if (request == null || memeEmojiPack == null) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS);
    }

    if (!request.getSub().equals(memeEmojiPack.getOwnerSub())) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.INVALID_ARGUMENT, "sub");
    }

    if (Boolean.TRUE.equals(memeEmojiPack.getIsDeleted())) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS);
    }

    if (MemeEmojiPackStatus.REFUNDED.equals(memeEmojiPack.getStatus())) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.ALREADY_REFUNDED_ITEM);
    }

    if (!REFUNDABLE_STATUSES.contains(memeEmojiPack.getStatus())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS,
          memeEmojiPack.getStatus() == null ? null : memeEmojiPack.getStatus().getCode());
    }

    if (MemeEmojiPackRefundReason.fromCode(request.getRefundReasonCode()) == null) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.INVALID_ARGUMENT,
          "refundReasonCode");
    }
  }
}
