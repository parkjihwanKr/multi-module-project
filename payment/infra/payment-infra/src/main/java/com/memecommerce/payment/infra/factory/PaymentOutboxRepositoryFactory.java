package com.memecommerce.payment.infra.factory;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.payment.infra.repository.PaymentOutboxRepositoryImplV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

public class PaymentOutboxRepositoryFactory {
  private PaymentOutboxRepositoryFactory(){}
  public static DynamoDbEnhancedClient ddb(){
    return AwsClients.ENH;
  }
  private static final String OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("PAYMENT_OUTBOX_TABLE"))
          .orElse("memecommerce-payment-outbox");
  private static volatile PaymentOutboxRepositoryImplV1 SINGLETON;
  public static PaymentOutboxRepositoryImplV1 fromEnv(){
    if (SINGLETON == null) {
      synchronized (PaymentOutboxRepositoryFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build();
        }
      }
    }
    return SINGLETON;
  }

  private static PaymentOutboxRepositoryImplV1 build(){
    return new PaymentOutboxRepositoryImplV1(ddb(), OUTBOX_TABLE, Clock.systemUTC());
  }
}
