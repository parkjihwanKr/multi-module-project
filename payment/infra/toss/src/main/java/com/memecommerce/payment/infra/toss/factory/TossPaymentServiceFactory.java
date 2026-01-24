package com.memecommerce.payment.infra.toss.factory;

import com.memecommerce.payment.infra.factory.PaymentCommandServiceFactory;
import com.memecommerce.payment.infra.toss.service.TossPaymentServiceImplV1;
import com.memecommerce.payment.infra.toss.service.TossPaymentsClient;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderServiceV1;
import java.time.Duration;
import java.util.Optional;

public final class TossPaymentServiceFactory {

  private static final String ENV_TOSS_BASE_URL =
      Optional.ofNullable(System.getenv("TOSS_BASE_URL"))
          .orElse("https://api.tosspayments.com");
  private static final String ENV_TOSS_SECRET_KEY =
      Optional.ofNullable(System.getenv("TOSS_SECRET_KEY"))
          .orElseThrow(() -> new IllegalStateException("TOSS_SECRET_KEY is required"));

  private static volatile PaymentCommandServiceV1 SINGLETON;

  private TossPaymentServiceFactory() {}

  public static PaymentCommandServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (TossPaymentServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = buildFromEnv();
        }
      }
    }
    return SINGLETON;
  }

  private static PaymentCommandServiceV1 buildFromEnv() {
    // 1) Toss HTTP 클라이언트
    TossPaymentsClient http = new TossPaymentsClient(
        ENV_TOSS_BASE_URL,
        ENV_TOSS_SECRET_KEY,
        Duration.ofSeconds(8)
    );

    // 2) PG 구현체
    PaymentProviderServiceV1 provider = new TossPaymentServiceImplV1(http);

    // 3) payment-infra의 공통 Factory + provider 주입
    return PaymentCommandServiceFactory.fromEnv(provider);
  }
}
