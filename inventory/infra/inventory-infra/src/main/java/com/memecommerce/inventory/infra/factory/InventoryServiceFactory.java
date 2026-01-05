package com.memecommerce.inventory.infra.factory;

import com.memecommerce.inventory.infra.repository.InventoryRepositoryImplV1;
import com.memecommerce.inventory.infra.service.InventoryServiceImplV1;
import com.memecommerce.inventory.port.repository.InventoryRepositoryV1;
import com.memecommerce.inventory.port.service.InventoryServiceV1;
import java.time.Clock;

public class InventoryServiceFactory {
  private static volatile InventoryServiceV1 SINGLETON;

  public static InventoryServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (InventoryServiceV1.class) {
        if (SINGLETON == null) {
          SINGLETON = build();
        }
      }
    }
    return SINGLETON;
  }

  private static InventoryServiceV1 build() {
    InventoryRepositoryV1 inventoryRepository = new InventoryRepositoryImplV1();
    return new InventoryServiceImplV1(inventoryRepository);
  }
}
