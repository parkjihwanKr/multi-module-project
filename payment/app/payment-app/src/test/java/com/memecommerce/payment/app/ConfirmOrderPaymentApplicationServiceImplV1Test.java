package com.memecommerce.payment.app;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicyImplV1;
import com.memecommerce.payment.contract.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.domain.entity.*;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ConfirmOrderPaymentApplicationServiceImplV1Test {
  private final OrderOutboundPortV1 order = mock(OrderOutboundPortV1.class);
  private final PaymentCommandServiceV1 payments = mock(PaymentCommandServiceV1.class);
  private final PaymentProviderGatewayServiceV1 gateway = mock(PaymentProviderGatewayServiceV1.class);
  private final ConfirmOrderPaymentApplicationServiceImplV1 service = new ConfirmOrderPaymentApplicationServiceImplV1(
      new ConfirmPaymentPolicyImplV1(), payments, gateway, () -> order);
  private final ConfirmOrderPaymentRequest request = ConfirmOrderPaymentRequest.of(
      "order-1", "buyer", "confirm-key-1", "TOSS", "provider-key-1", "KRW");

  @Test
  void usesOrderTotalClaimsPaymentBeforePgAndPersistsOneAggregatePayment() {
    givenOrder("buyer", List.of(new OrderSnapshot.Line("PRODUCT", "product-1", 2, null)));
    when(gateway.confirmAndApply(any())).thenReturn(provider("DONE", 12900L));
    when(payments.confirmSync(any())).thenReturn(payment());
    assertEquals("order-1", service.confirmOrder(request).getOrderId());
    var calls = inOrder(order, gateway, payments);
    calls.verify(order).getById("order-1");
    calls.verify(order).claimLinePayment("order-1", "buyer", "confirm-key-1", "provider-key-1", "TOSS", "KRW");
    var approval = ArgumentCaptor.forClass(ConfirmApplyProviderCommand.class);
    calls.verify(gateway).confirmAndApply(approval.capture());
    assertEquals(BigDecimal.valueOf(12900), approval.getValue().getTotalPrice());
    var stored = ArgumentCaptor.forClass(ConfirmPaymentCommand.class);
    calls.verify(payments).confirmSync(stored.capture());
    assertEquals("order-1", stored.getValue().getTargetItemId());
    assertEquals("confirm-key-1", stored.getValue().getIdempotencyKey());
    verify(order, never()).putPaymentConfirmedOutbox(any());
  }

  @Test
  void rejectsAnotherBuyerBeforePgApproval() {
    givenOrder("someone-else", List.of(new OrderSnapshot.Line("PRODUCT", "product-1", 1, null)));
    assertThrows(IllegalArgumentException.class, () -> service.confirmOrder(request));
    verifyNoInteractions(gateway, payments);
    verify(order, never()).claimLinePayment(any(), any(), any(), any(), any(), any());
  }

  @Test
  void rejectsOrderWithoutLinesBeforePgApproval() {
    givenOrder("buyer", List.of());
    assertThrows(IllegalArgumentException.class, () -> service.confirmOrder(request));
    verifyNoInteractions(gateway, payments);
  }

  @Test
  void failedPgMarksOrderFailureWithoutPersistingConfirmedPayment() {
    givenOrder("buyer", List.of(new OrderSnapshot.Line("PRODUCT", "product-1", 1, null)));
    when(gateway.confirmAndApply(any())).thenReturn(provider("FAILED", 0L));
    assertEquals("FAILED", service.confirmOrder(request).getProviderStatus());
    verify(order).failLinePayment("order-1", "confirm-key-1");
    verifyNoInteractions(payments);
  }

  @Test
  void rejectsMismatchedPgAmountWithoutPersistingConfirmedPayment() {
    givenOrder("buyer", List.of(new OrderSnapshot.Line("PRODUCT", "product-1", 1, null)));
    when(gateway.confirmAndApply(any())).thenReturn(provider("DONE", 1L));
    assertThrows(RuntimeException.class, () -> service.confirmOrder(request));
    verifyNoInteractions(payments);
  }

  @Test
  void storageFailurePropagatesAndRetryUsesSamePgKey() {
    givenOrder("buyer", List.of(new OrderSnapshot.Line("PRODUCT", "product-1", 1, null)));
    when(gateway.confirmAndApply(any())).thenReturn(provider("DONE", 12900L));
    when(payments.confirmSync(any())).thenThrow(new IllegalStateException("DDB unavailable")).thenReturn(payment());
    assertThrows(IllegalStateException.class, () -> service.confirmOrder(request));
    assertEquals("order-1", service.confirmOrder(request).getOrderId());
    var calls = ArgumentCaptor.forClass(ConfirmApplyProviderCommand.class);
    verify(gateway, times(2)).confirmAndApply(calls.capture());
    assertTrue(calls.getAllValues().stream().allMatch(command -> "confirm-key-1".equals(command.getIdempotencyKey())));
    verify(order, never()).failLinePayment(any(), any());
  }

  private void givenOrder(String buyer, List<OrderSnapshot.Line> lines) {
    when(order.getById("order-1")).thenReturn(OrderSnapshot.builder().id("order-1")
        .orderedSub(buyer).orderType("PRODUCT").idempotencyKey("prepare-key-1")
        .totalPrice(BigDecimal.valueOf(12900)).status("PAYMENT_PENDING").lines(lines).build());
  }

  @Test
  void storageFailureIsRecoveredByPgLookupWithoutRepeatedApproval() {
    givenOrder("buyer", List.of(new OrderSnapshot.Line("PRODUCT", "product-1", 1, null)));
    var retries = mock(com.memecommerce.payment.port.service.PaymentConfirmationRetryServiceV1.class);
    var first = retryTask(1);
    var second = retryTask(2);
    when(retries.claim(request)).thenReturn(first, second);
    var durable = new ConfirmOrderPaymentApplicationServiceImplV1(new ConfirmPaymentPolicyImplV1(), payments, gateway, () -> order, retries);
    when(gateway.confirmAndApply(any())).thenReturn(provider("DONE", 12900L));
    when(payments.confirmSync(any())).thenThrow(new IllegalStateException("storage unavailable")).thenReturn(payment());
    when(gateway.lookup("TOSS", "provider-key-1")).thenReturn(java.util.Optional.of(
        new com.memecommerce.payment.port.usecase.result.provider.LookupProviderPaymentResult(
            "order-1", "provider-key-1", "DONE", 12900L, "KRW", "CARD", "2026-10-10T00:00:00Z", "receipt")));
    assertThrows(IllegalStateException.class, () -> durable.confirmOrder(request));
    assertEquals("order-1", durable.confirmOrder(request).getOrderId());
    verify(gateway, times(1)).confirmAndApply(any());
    verify(gateway, times(1)).lookup("TOSS", "provider-key-1");
    verify(retries).failed(first, "PG_RESULT_UNKNOWN", true);
    verify(retries).done(second);
    verify(order, never()).failLinePayment(any(), any());
  }

  @Test
  void unknownPgResultIsRecordedWithoutApprovingAgainOrReleasingInventory() {
    givenOrder("buyer", List.of(new OrderSnapshot.Line("PRODUCT", "product-1", 1, null)));
    var retries = mock(com.memecommerce.payment.port.service.PaymentConfirmationRetryServiceV1.class);
    var task = retryTask(2);
    when(retries.claim(request)).thenReturn(task);
    when(gateway.lookup("TOSS", "provider-key-1")).thenReturn(java.util.Optional.empty());
    var durable = new ConfirmOrderPaymentApplicationServiceImplV1(new ConfirmPaymentPolicyImplV1(), payments, gateway, () -> order, retries);
    assertThrows(IllegalStateException.class, () -> durable.confirmOrder(request));
    verify(retries).failed(task, "PG_RESULT_UNKNOWN", true);
    verify(gateway, never()).confirmAndApply(any());
    verify(order, never()).failLinePayment(any(), any());
    verifyNoInteractions(payments);
  }

  private static com.memecommerce.common.contract.retry.RetryTask retryTask(int attempts) {
    var now = java.time.Instant.parse("2026-10-12T00:00:00Z");
    return com.memecommerce.common.contract.retry.RetryTask.of("confirm", "PG_CONFIRM", "{}",
        com.memecommerce.common.contract.retry.RetryState.of("PROCESSING", attempts, now, now, "", "",
            now.plusSeconds(120), "owner-" + attempts, now.plusSeconds(86400)));
  }
  private static ConfirmProviderResult provider(String status, long amount) {
    return new ConfirmProviderResult("TOSS", "provider-key-1", "receipt", "2026-10-10T00:00:00Z", status, amount, "KRW", "CARD");
  }
  private static Payment payment() {
    return Payment.builder().id("ORDER#order-1").itemTargetType(PaymentItemTargetType.ORDER)
        .amount(BigDecimal.valueOf(12900)).currency("KRW").provider(PaymentProvider.TOSS)
        .paymentKeyId("provider-key-1").paymentMethod("CARD").status(PaymentStatus.PENDING).build();
  }
}
