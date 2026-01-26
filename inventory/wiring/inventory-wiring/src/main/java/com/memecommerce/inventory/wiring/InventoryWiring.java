package com.memecommerce.inventory.wiring;

import com.memecommerce.inventory.domain.factory.InventoryFactory;
import com.memecommerce.inventory.infra.export.InventoryCommandOutboundPortImplV1;
import com.memecommerce.inventory.infra.export.InventoryOutboundPortImplV1;
import com.memecommerce.inventory.infra.factory.InventoryRepositoryFactory;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.repository.InventoryCrudRepositoryV1;
import com.memecommerce.inventory.port.repository.InventoryTxnRepositoryV1;
import java.time.Clock;

public final class InventoryWiring {
  private InventoryWiring() {}

  private static volatile InventoryOutboundPortV1 cachedPort;
  private static volatile InventoryQueryOutboundPortV1 cachedQueryPort;
  private static volatile InventoryCommandOutboundPortV1 cachedCommandPort;

  public static InventoryCommandOutboundPortV1 useCommandOutboundPort() {
    InventoryCommandOutboundPortV1 local = cachedCommandPort;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedCommandPort != null) return cachedCommandPort;

      // 1) infra 리소스(Repo) 준비
      InventoryTxnRepositoryV1 inventoryTxnRepository =
          InventoryRepositoryFactory.fromTxnEnv();

      // 2) 조립
      cachedCommandPort =
          new InventoryCommandOutboundPortImplV1(inventoryTxnRepository);

      return cachedCommandPort;
    }
  }

  public static InventoryOutboundPortV1 useOutboundPort() {
    InventoryOutboundPortV1 local = cachedPort;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedPort != null) return cachedPort;

      // 1) infra 리소스(Repo) 준비
      InventoryCrudRepositoryV1 inventoryCrudRepository =
          InventoryRepositoryFactory.fromCrudEnv();
      InventoryTxnRepositoryV1 inventoryTxnRepository =
          InventoryRepositoryFactory.fromTxnEnv();

      // 2) domain factory (순수 객체)
      InventoryFactory inventoryFactory = new InventoryFactory(Clock.systemUTC());

      // 3) 조립
      cachedPort = new InventoryOutboundPortImplV1(
          inventoryFactory,
          inventoryCrudRepository,
          inventoryTxnRepository
      );

      return cachedPort;
    }
  }

  public static InventoryQueryOutboundPortV1 useQueryOutboundPort() {
    InventoryQueryOutboundPortV1 local = cachedQueryPort;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedQueryPort != null) return cachedQueryPort;

      cachedQueryPort = (InventoryQueryOutboundPortV1) useOutboundPort();

      return cachedQueryPort;
    }
  }
}
