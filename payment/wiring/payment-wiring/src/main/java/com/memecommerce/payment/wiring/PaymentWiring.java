package com.memecommerce.payment.wiring;

import com.memecommerce.order.port.export.OrderOutboundPortV1;
import com.memecommerce.order.wiring.OrderWiring;
import com.memecommerce.payment.app.service.PaymentApplicationServiceImplV1;
import com.memecommerce.payment.infra.factory.PaymentTxnRepositoryFactory;
import com.memecommerce.payment.infra.toss.factory.TossPaymentServiceFactory;
import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV1;
import com.memecommerce.payment.port.service.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import java.util.Locale;
import java.util.Optional;

public class PaymentWiring {

  private static final String ENV_PROVIDER =
      Optional.ofNullable(System.getenv("PAYMENT_PROVIDER"))
          .orElse("toss");

  private PaymentWiring() {}

  private static volatile PaymentCommandServiceV1 paymentCommandService;
  private static volatile PaymentApplicationServiceV1 paymentApplicationService;

  public static PaymentCommandServiceV1 paymentCommandService() {
    PaymentCommandServiceV1 local = paymentCommandService;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentCommandService != null) return paymentCommandService;

      paymentCommandService = buildCommandServiceByProvider(ENV_PROVIDER);
      return paymentCommandService;
    }
  }

  public static PaymentApplicationServiceV1 paymentApplicationService() {
    PaymentApplicationServiceV1 local = paymentApplicationService;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentApplicationService != null) return paymentApplicationService;

      // 다른 BC 의존은 wiring에서만 해결
      OrderOutboundPortV1 orderOutboundPort = OrderWiring.useOutboundPort();

      PaymentCommandServiceV1 cmd = paymentCommandService();
      PaymentTxnRepositoryV1 paymentTxnRepository
          = PaymentTxnRepositoryFactory.fromEnv();
      paymentApplicationService = new PaymentApplicationServiceImplV1(
          cmd, orderOutboundPort, paymentTxnRepository);
      return paymentApplicationService;
    }
  }

  private static PaymentCommandServiceV1 buildCommandServiceByProvider(String providerRaw) {
    String p = normalize(providerRaw);

    switch (p) {
      case "toss":
        // toss 모듈이 provider 구현체를 만들고,
        // payment-infra 팩토리에 provider를 주입해서 CommandService까지 조립해줌
        return TossPaymentServiceFactory.fromEnv();

      // 로컬 테스트/개발용으로 provider를 더 붙일 예정이면 여기에 추가
      // case "mock":
      //   return MockPaymentServiceFactory.fromEnv();

      default:
        throw new IllegalStateException(
            "Unsupported PAYMENT_PROVIDER=" + providerRaw + " (supported: toss)"
        );
    }
  }

  private static String normalize(String v) {
    if (v == null) return "";
    return v.trim().toLowerCase(Locale.ROOT);
  }
}
