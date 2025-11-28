package com.memecommerce.payment.infra.factory;

import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.domain.port.PaymentProviderServiceV1;
import com.memecommerce.payment.domain.repository.PaymentRepositoryV1;
import com.memecommerce.payment.domain.service.PaymentCommandServiceImplV1;
import com.memecommerce.payment.domain.service.PaymentCommandServiceV1;
import com.memecommerce.payment.infra.repository.PaymentRepositoryImplV1;
import java.net.URI;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PaymentServiceFactory {
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("PAYMENT_TABLE"))
      .orElse("memecommerce-products");
  private static final String ENV_REGION
      = Optional.ofNullable(System.getenv("AWS_REGION"))
      .orElse("ap-northeast-2");
  private static final String ENV_ENDPOINT
      = System.getenv("DYNAMO_ENDPOINT");

  private static volatile PaymentCommandServiceV1 SINGLETON;

  private PaymentServiceFactory() {}

  /** 프로덕션/람다 기본 조립 */
  public static PaymentCommandServiceV1 fromEnv(
      PaymentProviderServiceV1 paymentProviderService) {
    if (SINGLETON == null) {
      synchronized (PaymentServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build(
              defaultEnhanced(), ENV_TABLE, Clock.systemUTC(),
              paymentProviderService);
        }
      }
    }
    return SINGLETON;
  }

  public static PaymentCommandServiceV1 from(
      DynamoDbEnhancedClient enhanced, String tableName, Clock clock,
      PaymentProviderServiceV1 paymentProviderService) {
    return build(enhanced, tableName, clock, paymentProviderService);
  }

  public static PaymentCommandServiceV1 from(
      DynamoDbEnhancedClient enhanced, String tableName,
      PaymentProviderServiceV1 paymentProviderService) {
    return build(enhanced, tableName, Clock.systemUTC(), paymentProviderService);
  }

  private static PaymentCommandServiceV1 build(
      DynamoDbEnhancedClient enhanced, String tableName, Clock clock,
      PaymentProviderServiceV1 paymentProviderService) {
    PaymentRepositoryV1 repo
        = new PaymentRepositoryImplV1(enhanced, tableName);
    PaymentFactory factory
        = new PaymentFactory(clock);
    return new PaymentCommandServiceImplV1(
        factory, repo, paymentProviderService);
  }

  private static DynamoDbEnhancedClient defaultEnhanced() {
    var ddbBuilder = DynamoDbClient.builder()
        .region(Region.of(ENV_REGION))
        .credentialsProvider(DefaultCredentialsProvider.create());

    if (ENV_ENDPOINT != null && !ENV_ENDPOINT.isBlank()) {
      ddbBuilder.endpointOverride(URI.create(ENV_ENDPOINT));
    }
    return DynamoDbEnhancedClient.builder().dynamoDbClient(ddbBuilder.build()).build();
  }
}
