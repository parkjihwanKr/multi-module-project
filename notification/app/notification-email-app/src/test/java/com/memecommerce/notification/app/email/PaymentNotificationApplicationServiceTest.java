package com.memecommerce.notification.app.email;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.memecommerce.notification.port.email.service.PaymentNotificationOutboxServiceV1;
import com.memecommerce.notification.port.email.usecase.request.ConsumePaymentNotificationRequest;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import org.junit.jupiter.api.Test;
class PaymentNotificationApplicationServiceTest {
  private final UserQueryOutboundPortV1 users = mock(UserQueryOutboundPortV1.class);
  private final PaymentNotificationOutboxServiceV1 outbox = mock(PaymentNotificationOutboxServiceV1.class);
  private final PaymentNotificationApplicationServiceImplV1 service = new PaymentNotificationApplicationServiceImplV1(users, outbox);
  private ConsumePaymentNotificationRequest request(String type) {
    return ConsumePaymentNotificationRequest.of("event", type, "payment", "order", "user", "12000", "KRW");
  }
  @Test void confirmedCreatesEmailOnly() {
    var request = request("PAYMENT_CONFIRMED");
    when(users.getEmail("user")).thenReturn("member@example.com");
    service.consume(request);
    verify(outbox).createEmail(request, "member@example.com");
    verifyNoMoreInteractions(outbox);
  }
  @Test void completedRefundCreatesInAppAndOneEmail() {
    var request = request("ORDER_REFUND_COMPLETED");
    when(users.getEmail("user")).thenReturn("member@example.com");
    service.consume(request);
    var order = inOrder(outbox, users);
    order.verify(outbox).createInApp(request);
    order.verify(users).getEmail("user");
    order.verify(outbox).createEmail(request, "member@example.com");
    verifyNoMoreInteractions(outbox);
  }
  @Test void emailLookupFailurePreservesInAppAndAllowsRetry() {
    var request = request("ORDER_REFUND_COMPLETED");
    when(users.getEmail("user")).thenThrow(new IllegalStateException("retry"));
    assertThrows(IllegalStateException.class, () -> service.consume(request));
    verify(outbox).createInApp(request);
    verifyNoMoreInteractions(outbox);
  }
  @Test void unfinishedRefundCannotBeConsumed() {
    assertThrows(IllegalArgumentException.class, () -> request("PAYMENT_REFUND_REQUESTED"));
    verifyNoInteractions(users, outbox);
  }
}
