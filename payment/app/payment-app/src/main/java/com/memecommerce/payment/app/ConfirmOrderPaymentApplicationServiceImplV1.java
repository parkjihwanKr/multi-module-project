package com.memecommerce.payment.app;

import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.payment.app.plan.ConfirmPaymentPlan;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicy;
import com.memecommerce.payment.contract.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.contract.usecase.response.ConfirmOrderPaymentResponse;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.payment.port.usecase.snapshot.PaymentConfirmTargetSnapshot;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import com.memecommerce.payment.contract.app.ConfirmOrderPaymentApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentConfirmationRetryServiceV1;
import com.memecommerce.common.contract.retry.RetryTask;

@RequiredArgsConstructor
public final class ConfirmOrderPaymentApplicationServiceImplV1 implements ConfirmOrderPaymentApplicationServiceV1 {
  private final ConfirmPaymentPolicy confirmPolicy;
  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final Supplier<OrderOutboundPortV1> orderOutboundPortSupplier;
  private final PaymentConfirmationRetryServiceV1 retryService;
  private final String expectedStorageScope;

  public ConfirmOrderPaymentApplicationServiceImplV1(ConfirmPaymentPolicy policy,
      PaymentCommandServiceV1 commands, PaymentProviderGatewayServiceV1 provider,
      Supplier<OrderOutboundPortV1> orders, PaymentConfirmationRetryServiceV1 retries) {
    this(policy, commands, provider, orders, retries, null);
  }

  public ConfirmOrderPaymentApplicationServiceImplV1(ConfirmPaymentPolicy policy,
      PaymentCommandServiceV1 commands, PaymentProviderGatewayServiceV1 provider,
      Supplier<OrderOutboundPortV1> orders) {
    this(policy, commands, provider, orders, null);
  }

  @Override public void recoverDueConfirmations() {
    if (retryService == null) return;
    for (ConfirmOrderPaymentRequest request : retryService.getDueRequests()) {
      try { confirmOrder(request); }
      catch (RuntimeException failure) {
        org.slf4j.LoggerFactory.getLogger(getClass()).warn("결제 대사 실패 orderId={}", request.getOrderId());
      }
    }
  }

  @Override
  public ConfirmOrderPaymentResponse confirmOrder(ConfirmOrderPaymentRequest request) {
    // 1) 다건 주문 aggregate를 조회한다. 결제 금액은 클라이언트 입력값을 신뢰하지 않는다.
    OrderSnapshot order = orderOutboundPortSupplier.get().getById(request.getOrderId());
    if (!request.getSub().equals(order.getOrderedSub()) || order.getLines().isEmpty())
      throw new IllegalArgumentException("결제 가능한 본인의 항목 기반 주문이 아닙니다.");
    if (expectedStorageScope != null && !expectedStorageScope.equals(order.getStorageScope()))
      throw new IllegalArgumentException("주문을 접수한 일반·타임세일 결제 경로를 사용해야 합니다.");
    RetryTask task = retryService == null ? null : retryService.claim(request);
    if (task != null && "FAILED".equals(task.getRetryState().getStatus()))
      throw new IllegalStateException("결제 결과를 확인할 수 없습니다. 운영자 확인이 필요합니다.");
    try {
    orderOutboundPortSupplier
        .get()
        .claimLinePayment(
            order.getId(),
            request.getSub(),
            request.getIdempotencyKey(),
            request.getPaymentKey(),
            request.getProvider(),
            request.getCurrency());
    PaymentConfirmTargetSnapshot target =
        PaymentConfirmTargetSnapshot.of(
            order.getId(),
            order.getOrderType(),
            order.getId(),
            order.getIdempotencyKey(),
            order.getTotalPrice(),
            1L,
            "PAYMENT_PENDING",
            order.getOrderedSub());

    // 2) 주문 총액으로 PG 승인을 요청한다.
    ConfirmProviderResult providerResult;
    boolean reconcile = task != null && (task.getRetryState().isTerminal() || task.getRetryState().getAttemptCount() > 1
        || !"PAYMENT_PENDING".equals(order.getStatus()));
    if (reconcile) {
      // 2) 승인 결과가 불명확하거나 재실행된 요청은 승인 API를 다시 호출하지 않는다.
      var payment = paymentProviderGatewayService.lookup(request.getProvider(), request.getPaymentKey())
          .orElseThrow(() -> new IllegalStateException("PG 승인 결과가 아직 확인되지 않았습니다."));
      if (!request.getOrderId().equals(payment.orderId()) || !request.getPaymentKey().equals(payment.paymentKey()))
        throw new IllegalArgumentException("PG 결제 주문 정보가 일치하지 않습니다.");
      if ("ABORTED".equals(payment.status())) {
        orderOutboundPortSupplier.get().failLinePayment(order.getId(), request.getIdempotencyKey());
        if (!task.getRetryState().isTerminal()) retryService.done(task);
        return ConfirmOrderPaymentResponse.failed(null, order.getId(), order.getId(), request.getIdempotencyKey(),
            order.getTotalPrice(), request.getCurrency(), request.getProvider(), request.getPaymentKey(),
            payment.method(), "PG_FAILED", "FAILED");
      }
      if (!"DONE".equals(payment.status())) throw new IllegalStateException("PG 결제 결과가 아직 확정되지 않았습니다.");
      providerResult = new ConfirmProviderResult(request.getProvider(), payment.paymentKey(), payment.receipt(),
          payment.approvedAt(), payment.status(), payment.amount(), payment.currency(), payment.method());
    } else {
      providerResult = paymentProviderGatewayService.confirmAndApply(
            ConfirmApplyProviderCommand.of(
                order.getId(),
                order.getId(),
                request.getProvider(),
                request.getPaymentKey(),
                request.getIdempotencyKey(),
                order.getTotalPrice(),
                1L,
                request.getCurrency()));
    }

    // 3) 주문 소유자·상태·PG 응답을 app policy에서 검증한다.
    ConfirmPaymentPlan plan =
        confirmPolicy.plan(request, target, providerResult, request.getIdempotencyKey());
    if ("FAILED".equals(plan.getProviderStatus())) {
      orderOutboundPortSupplier
          .get()
          .failLinePayment(order.getId(), request.getIdempotencyKey());
      if (task != null && !task.getRetryState().isTerminal()) retryService.done(task);
      return ConfirmOrderPaymentResponse.failed(
          null,
          order.getId(),
          order.getId(),
          request.getIdempotencyKey(),
          order.getTotalPrice(),
          request.getCurrency(),
          plan.getProvider(),
          plan.getProviderPaymentKey(),
          plan.getMethod(),
          "PG_FAILED",
          plan.getProviderStatus());
    }

    // 4) payment과 PAYMENT_CONFIRMED outbox를 하나의 DynamoDB transaction으로 저장한다.
    Payment payment =
        paymentCommandService.confirmSync(
            ConfirmPaymentCommand.of(
                order.getId(),
                order.getId(),
                request.getIdempotencyKey(),
                plan.getProvider(),
                plan.getProviderPaymentKey(),
                plan.getCurrency(),
                plan.getAmount(),
                plan.getMethod(),
                plan.getApprovedAt(),
                1L,
                plan.getRawReceipt()));
    if (task != null && !task.getRetryState().isTerminal()) retryService.done(task);

    return ConfirmOrderPaymentResponse.of(
        payment.getId(),
        order.getId(),
        order.getId(),
        request.getIdempotencyKey(),
        payment.getAmount(),
        payment.getCurrency(),
        payment.getProvider().getCode(),
        payment.getPaymentKeyId(),
        payment.getPaymentMethod(),
        payment.getStatus().getCode(),
        plan.getProviderStatus(),
        order.getStatus(),
        null);
    } catch (RuntimeException failure) {
      if (task != null && !task.getRetryState().isTerminal()) {
        try { retryService.failed(task, failure instanceof IllegalArgumentException ? "CONFIRMATION_INVALID" : "PG_RESULT_UNKNOWN",
            !(failure instanceof IllegalArgumentException)); }
        catch (RuntimeException recordFailure) { failure.addSuppressed(recordFailure); }
      }
      throw failure;
    }
  }

}
