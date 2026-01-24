package com.memecommerce.order.infra.factory;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.order.infra.repository.OrderRepositoryImplV1;
import com.memecommerce.order.infra.txn.OrderTxnRepositoryImplV1;
import com.memecommerce.order.port.repository.OrderRepositoryV1;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class OrderRepositoryFactory {
  private OrderRepositoryFactory() {}
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("ORDERS_TABLE"))
      .orElse("memecommerce-orders");
  private static final String OUTBOX_ENV_TABLE
      = Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
      .orElse("memecommerce-orders-outbox");
  private static volatile OrderRepositoryV1 SINGLETON;
  private static volatile OrderTxnRepositoryV1 TXN_SINGLETON;
  public static DynamoDbClient ddb(){
    return AwsClients.DDB;
  }
  public static DynamoDbEnhancedClient enhanced(){
    return AwsClients.ENH;
  }

  public static OrderRepositoryV1 fromEnv() {
    if (SINGLETON == null)
      synchronized (OrderServiceFactory.class) {
        if (SINGLETON == null)
          SINGLETON = build(enhanced());
      }
    return SINGLETON;
  }

  public static OrderTxnRepositoryV1 fromTxnEnv() {
    if (TXN_SINGLETON == null)
      synchronized (OrderServiceFactory.class) {
        if (TXN_SINGLETON == null)
          TXN_SINGLETON = buildTxn(ddb());
      }
    return TXN_SINGLETON;
  }

  private static OrderRepositoryV1 build(DynamoDbEnhancedClient client) {
    return new OrderRepositoryImplV1(client, ENV_TABLE);
  }

  private static OrderTxnRepositoryV1 buildTxn(DynamoDbClient client) {
    Clock clock = Clock.systemUTC();
    return new OrderTxnRepositoryImplV1(
        client, clock, ENV_TABLE, OUTBOX_ENV_TABLE);
  }
}
