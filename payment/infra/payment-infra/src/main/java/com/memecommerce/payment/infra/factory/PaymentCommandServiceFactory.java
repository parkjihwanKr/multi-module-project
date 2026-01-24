package com.memecommerce.payment.infra.factory;

import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.infra.repository.PaymentRepositoryImplV1;
import com.memecommerce.payment.infra.service.PaymentCommandServiceImplV1;
import com.memecommerce.payment.port.repository.PaymentRepositoryV1;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderServiceV1;
import java.net.URI;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PaymentCommandServiceFactory {
  private static volatile PaymentCommandServiceV1 SINGLETON;

  private PaymentCommandServiceFactory() {}

  public static PaymentCommandServiceV1 fromEnv(PaymentProviderServiceV1 provider) {
    if (SINGLETON == null) {
      synchronized (PaymentCommandServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build(Clock.systemUTC(), provider);
        }
      }
    }
    return SINGLETON;
  }

  public static PaymentCommandServiceV1 from(
      Clock clock, PaymentProviderServiceV1 provider) {
    return build(clock, provider);
  }

  public static PaymentCommandServiceV1 from(PaymentProviderServiceV1 provider) {
    return build(Clock.systemUTC(), provider);
  }

  private static PaymentCommandServiceV1 build(
      Clock clock, PaymentProviderServiceV1 provider) {
    if (provider == null) {
      throw new IllegalArgumentException("provider is required");
    }

    PaymentRepositoryV1 repo = PaymentRepositoryFactory.fromEnv();
    PaymentFactory factory = new PaymentFactory(clock);

    return new PaymentCommandServiceImplV1(factory, repo, provider);
  }
}
