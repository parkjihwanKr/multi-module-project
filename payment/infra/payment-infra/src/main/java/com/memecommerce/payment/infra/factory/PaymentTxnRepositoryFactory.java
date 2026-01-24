package com.memecommerce.payment.infra.factory;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.payment.infra.repository.PaymentTxnRepositoryImplV1;
import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PaymentTxnRepositoryFactory {
  private PaymentTxnRepositoryFactory() {}

  public static DynamoDbClient ddb(){
    return AwsClients.DDB;
  }

  private static final String INVENTORY_RESERVATION_TABLE =
      Optional.ofNullable(System.getenv("INVENTORY_RESERVATION_TABLE"))
          .orElse("memecommerce-inventory-reservations");
  private static final String PAYMENT_TABLE =
      Optional.ofNullable(System.getenv("PAYMENT_TABLE"))
          .orElse("memecommerce-payments");
  private static final String ORDER_TABLE =
      Optional.ofNullable(System.getenv("ORDER_TABLE"))
          .orElse("memecommerce-orders");
  private static final String OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("PAYMENT_OUTBOX_TABLE"))
          .orElse("memecommerce-payment-outbox");

  private static volatile PaymentTxnRepositoryV1 SINGLETON;
  public static PaymentTxnRepositoryV1 fromEnv(){
    if (SINGLETON == null) {
      synchronized (PaymentRepositoryFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build();
        }
      }
    }
    return SINGLETON;
  }

  private static PaymentTxnRepositoryV1 build(){
    return new PaymentTxnRepositoryImplV1(
        ddb(), INVENTORY_RESERVATION_TABLE, PAYMENT_TABLE, ORDER_TABLE, OUTBOX_TABLE);
  }
}
