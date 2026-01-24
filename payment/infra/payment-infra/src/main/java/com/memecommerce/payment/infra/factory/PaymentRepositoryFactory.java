package com.memecommerce.payment.infra.factory;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.payment.infra.repository.PaymentRepositoryImplV1;
import com.memecommerce.payment.port.repository.PaymentRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

public class PaymentRepositoryFactory {
  private PaymentRepositoryFactory() {}

  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("PAYMENTS_TABLE"))
      .orElse("memecommerce-payments");
  private static volatile PaymentRepositoryV1 SINGLETON;

  public static DynamoDbEnhancedClient ddb(){
    return AwsClients.ENH;
  }

  public static PaymentRepositoryV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (PaymentRepositoryV1.class) {
        if (SINGLETON == null) {
          SINGLETON = build(ddb());
        }
      }
    }
    return SINGLETON;
  }

  private static PaymentRepositoryV1 build(DynamoDbEnhancedClient enhanced){
    return new PaymentRepositoryImplV1(enhanced, ENV_TABLE);
  }
}
