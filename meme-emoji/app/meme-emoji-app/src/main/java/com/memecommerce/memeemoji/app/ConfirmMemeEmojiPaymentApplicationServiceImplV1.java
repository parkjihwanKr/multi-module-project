package com.memecommerce.memeemoji.app;

import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiTargetSnapshot;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.app.ConfirmMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.port.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.port.usecase.request.ConfirmMemeEmojiPaymentRequest;
import com.memecommerce.memeemoji.port.usecase.response.ConfirmMemeEmojiPaymentResponse;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.PaymentOutboundConstants;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ConfirmMemeEmojiPaymentApplicationServiceImplV1
    implements ConfirmMemeEmojiApplicationServiceV1 {
  // 내부 BC
  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiPolicies policies;

  // 외부 BC
  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final PaymentCommandOutboundPortV1 paymentCommandOutboundPort;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;

  @Override
  public ConfirmMemeEmojiPaymentResponse confirmPayment(ConfirmMemeEmojiPaymentRequest request) {
    userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    MemeEmojiTargetSnapshot memeEmojiTargetSnapshot = getTargetSnapshot(request.getId());
    MemeEmojiPack memeEmojiPack = memeEmojiTargetSnapshot.getMemeEmojiPack();
    policies.confirmPayment().validate(
        memeEmojiPack.getIsDeleted(), memeEmojiPack.getStatus(),
        memeEmojiPack.getAmount(), request.getAmount());

    ConfirmProviderResult providerResult =
        paymentProviderGatewayService.confirmAndApply(
            ConfirmApplyProviderCommand.of(
                request.getOrderId(),
                memeEmojiPack.getId(),
                PaymentOutboundConstants.PROVIDER_TOSS,
                request.getPaymentKey(),
                request.getIdempotencyKey(),
                memeEmojiPack.getAmount(),
                1L,
                request.getCurrency()));

    if (!PaymentOutboundConstants.PROVIDER_STATUS_DONE.equals(providerResult.getProviderStatus()))
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_COMPLETED_PAYMENT);

    BigDecimal confirmedAmount = toConfirmedAmount(providerResult.getAmount(), request.getAmount());

    String paymentTargetId = request.getOrderId();
    String paymentProductId = memeEmojiPack.getId();

    paymentCommandOutboundPort.createTarget(
        CreateTargetPaymentCommand.of(
            PaymentOutboundConstants.TARGET_TYPE_MEME_EMOJI,
            paymentTargetId,
            paymentProductId,
            request.getIdempotencyKey(),
            1L,
            providerResult.getProvider(),
            confirmedAmount,
            providerResult.getCurrency(),
            providerResult.getProviderPaymentKey(),
            providerResult.getProviderStatus(),
            providerResult.getMethod(),
            providerResult.getApprovedAt(),
            providerResult.getRawReceipt()));

    return ConfirmMemeEmojiPaymentResponse.from(memeEmojiPack);
  }


  private BigDecimal toConfirmedAmount(Long providerAmount, Long requestAmount) {
    if (providerAmount == null || !providerAmount.equals(requestAmount))
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS);

    return BigDecimal.valueOf(providerAmount);
  }

  private MemeEmojiTargetSnapshot getTargetSnapshot(String id) {
    MemeEmojiPack memeEmojiPack = memeEmojiQueryService.getById(id);
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(memeEmojiPack.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getSnapshotById(memeEmojiPack.getEmojiId());

    return MemeEmojiTargetSnapshot.of(memeSnapshot, emojiPackSnapshot, memeEmojiPack);
  }
}
