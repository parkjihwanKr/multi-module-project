package com.memecommerce.order.infra.factory;

import com.memecommerce.order.infra.txn.OrderTxnRepositoryImplV1;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class OrderTxnRepositoryFactory {
  private static final String ORDER_ENV_TABLE
      = Optional.ofNullable(System.getenv("ORDERS_TABLE"))
      .orElse("memecommerce-orders");
  private static final String PRODUCTS_ENV_TABLE
      = Optional.ofNullable(System.getenv("PRODUCTS_TABLE"))
      .orElse("memecommerce-products");
  private static final String INVENTORY_RESERVATION_ENV_TABLE
      = Optional.ofNullable(System.getenv("RESERVATIONS_TABLE"))
      .orElse("memecommerce-inventory-reservations");
  private static final String INVENTORY_ENV_TABLE
      = Optional.ofNullable(System.getenv("INVENTORY_TABLE"))
      .orElse("memecommerce-inventory");
  private static volatile OrderTxnRepositoryV1 SINGLETON;

  private OrderTxnRepositoryFactory() {}

  public static OrderTxnRepositoryV1 create(
      DynamoDbClient dynamoDb,
      Clock clock,
      String orderTable,
      String reservationTable,
      String inventoryTable
  ) {
    OrderTxnRepositoryV1 local = SINGLETON;
    if (local == null) {
      synchronized (OrderTxnRepositoryFactory.class) {
        local = SINGLETON;
        if (local == null) {
          local = new OrderTxnRepositoryImplV1(
              dynamoDb, clock, orderTable, reservationTable, inventoryTable);
          SINGLETON = local;
        }
      }
    }
    return local;
  }

  public static OrderTxnRepositoryV1 fromEnv() {
    DynamoDbClient dynamoDb = DynamoDbClient.create();
    Clock clock = Clock.systemUTC();

    return new OrderTxnRepositoryImplV1(
        dynamoDb, clock, ORDER_ENV_TABLE,
        INVENTORY_RESERVATION_ENV_TABLE, INVENTORY_ENV_TABLE);
  }
}
