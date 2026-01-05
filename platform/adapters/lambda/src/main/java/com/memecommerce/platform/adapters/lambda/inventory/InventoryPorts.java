package com.memecommerce.platform.adapters.lambda.inventory;

import com.memecommerce.inventory.infra.factory.InventoryServiceFactory;
import com.memecommerce.inventory.port.service.InventoryServiceV1;

public final class InventoryPorts {
  private static final InventoryServiceV1 INVENTORY_SERVICE = create();

  private InventoryPorts() {}

  private static InventoryServiceV1 create() {
    return InventoryServiceFactory.fromEnv();
  }

  public static InventoryServiceV1 inventoryService(){
    return INVENTORY_SERVICE;
  }
}
