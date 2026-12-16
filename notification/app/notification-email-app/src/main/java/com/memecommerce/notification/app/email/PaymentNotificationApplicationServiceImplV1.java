package com.memecommerce.notification.app.email;

import com.memecommerce.notification.port.email.service.PaymentNotificationApplicationServiceV1;
import com.memecommerce.notification.port.email.service.PaymentNotificationOutboxServiceV1;
import com.memecommerce.notification.port.email.usecase.request.ConsumePaymentNotificationRequest;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class PaymentNotificationApplicationServiceImplV1 implements PaymentNotificationApplicationServiceV1 {
  private final UserQueryOutboundPortV1 users;
  private final PaymentNotificationOutboxServiceV1 outbox;

  @Override
  public void consume(ConsumePaymentNotificationRequest request) {
    // 1) 주문 환불 완료 알림은 이메일 장애와 독립적으로 먼저 저장한다.
    if (request.isRefund()) outbox.createInApp(request);
    // 2) 회원 DB의 확정된 이메일을 조회한다. 변경 대기 주소는 사용하지 않는다.
    String email = users.getEmail(request.getSub());
    if (email == null || !email.matches("^[^\\s<>@]+@[^\\s<>@]+\\.[^\\s<>@]+$"))
      throw new IllegalStateException("이메일을 발송할 회원 주소를 확인할 수 없습니다.");
    // 3) 동일 결제 이벤트 재처리에는 같은 이메일 Outbox를 재사용한다.
    outbox.createEmail(request, email);
  }
}
