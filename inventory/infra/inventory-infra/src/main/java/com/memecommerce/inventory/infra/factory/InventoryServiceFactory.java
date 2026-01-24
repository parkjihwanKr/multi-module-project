package com.memecommerce.inventory.infra.factory;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.inventory.domain.factory.InventoryFactory;
import com.memecommerce.inventory.infra.repository.InventoryRepositoryImplV1;
import com.memecommerce.inventory.infra.service.InventoryServiceImplV1;
import com.memecommerce.inventory.port.repository.InventoryRepositoryV1;
import com.memecommerce.inventory.port.service.InventoryServiceV1;
import java.time.Clock;
import software.amazon.awssdk.awscore.AwsClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

public class InventoryServiceFactory {
  private static volatile InventoryServiceV1 SINGLETON;
  private static volatile InventoryFactory INVENTORY_FACTORY;

  public static InventoryServiceV1 fromEnv() {
    InventoryServiceV1 local = SINGLETON;
    if (local != null) return local;

    synchronized (InventoryServiceFactory.class) {
      if (SINGLETON == null) SINGLETON = build();
      return SINGLETON;
    }
  }

  public static InventoryFactory fromFactoryEnv() {
    InventoryFactory local = INVENTORY_FACTORY;
    if (local != null) return local;

    synchronized (InventoryServiceFactory.class) {
      if (INVENTORY_FACTORY == null)
        INVENTORY_FACTORY = build(Clock.systemUTC());
      return INVENTORY_FACTORY;
    }
  }

  private static InventoryServiceV1 build() {
    InventoryRepositoryV1 inventoryRepository = InventoryRepositoryFactory.fromEnv();
    return new InventoryServiceImplV1(inventoryRepository);
  }

  private static InventoryFactory build(Clock clock) {
    return new InventoryFactory(clock);
  }
}
