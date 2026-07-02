package com.memecommerce.memeemoji.app;

import com.memecommerce.memeemoji.app.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.contract.app.RefundMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.usecase.request.RefundMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.response.RefundMemeEmojiResponse;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.RefundMemeEmojiCommand;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.payment.port.export.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.export.usecase.command.RequestRefundPaymentCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RefundMemeEmojiApplicationServiceImplV1 implements RefundMemeEmojiApplicationServiceV1 {

  private static final String PAYMENT_TARGET_TYPE_MEME_EMOJI = "MEME_EMOJI";

  private final MemeEmojiQueryServiceV1 queryService;
  private final MemeEmojiCommandServiceV1 commandService;
  private final MemeEmojiPolicies policies;
  private final PaymentOutboundPortV1 paymentOutboundPort;

  @Override
  public RefundMemeEmojiResponse refund(RefundMemeEmojiRequest request) {
    // 1) Load target
    MemeEmojiPack before = queryService.getById(request.getId());

    // 2) Validate refund
    policies.refund().validateCanRefund(request, before);

    // 3) Request payment refund
    PaymentSnapshot paymentSnapshot =
        paymentOutboundPort.requestRefund(
            RequestRefundPaymentCommand.of(
                PAYMENT_TARGET_TYPE_MEME_EMOJI,
                before.getId(),
                request.getRefundReasonCode(),
                request.getIdempotencyKey(),
                request.getSub()));

    // 4) Record refund metadata
    MemeEmojiPack after =
        commandService.refund(
            RefundMemeEmojiCommand.of(
                request.getId(), before.getVer(), request.getRefundReasonCode()));

    // 5) Return refund result
    return RefundMemeEmojiResponse.of(
        after.getId(),
        after.getStatus().getCode(),
        paymentSnapshot.getProvider(),
        paymentSnapshot.getProviderStatus(),
        paymentSnapshot.getAmount(),
        paymentSnapshot.getPaymentKey());
  }
}
