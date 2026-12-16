package com.memecommerce.emoji.app;

import com.memecommerce.emoji.app.policy.EmojiPolicies;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.app.RefundEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiCrudPackReaderV1;
import com.memecommerce.emoji.port.service.EmojiTxnServiceV1;
import com.memecommerce.emoji.port.usecase.command.RefundEmojiCommand;
import com.memecommerce.emoji.port.usecase.request.RefundEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.response.RefundEmojiPackResponse;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.payment.port.export.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.export.usecase.command.RequestRefundPaymentCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RefundEmojiApplicationServiceImplV1 implements RefundEmojiApplicationServiceV1 {

  public static final String PAYMENT_TARGET_TYPE_EMOJI = "EMOJI";
  private final EmojiCrudPackReaderV1 queryService;
  private final EmojiTxnServiceV1 txnService;
  private final EmojiPolicies policies;
  private final PaymentOutboundPortV1 paymentOutboundPort;

  @Override
  public RefundEmojiPackResponse refund(RefundEmojiPackRequest request) {
    EmojiPack before = queryService.getById(request.getId());

    policies.validateRefund(request, before);

    PaymentSnapshot paymentSnapshot =
        paymentOutboundPort.requestRefund(
            RequestRefundPaymentCommand.of(
                PAYMENT_TARGET_TYPE_EMOJI,
                before.getId(),
                request.getReasonCode(),
                request.getIdempotencyKey(),
                request.getSub()));

    EmojiPack after = txnService.refund(
        RefundEmojiCommand.of(request.getId(), before.getVer(), request.getReasonCode()));

    return RefundEmojiPackResponse.of(
        after.getId(),
        after.getStatus().getCode(),
        paymentSnapshot.getProvider(),
        paymentSnapshot.getProviderStatus(),
        paymentSnapshot.getAmount(),
        paymentSnapshot.getPaymentKey());
  }
}
