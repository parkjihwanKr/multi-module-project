package com.memecommerce.inventory.wiring;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.inventory.domain.factory.InventoryFactory;
import com.memecommerce.inventory.infra.export.InventoryCommandOutboundPortImplV1;
import com.memecommerce.inventory.infra.export.InventoryQueryOutboundPortImplV1;
import com.memecommerce.inventory.infra.repository.InventoryAtomicRepositoryImplV1;
import com.memecommerce.inventory.infra.repository.InventoryCrudRepositoryImplV1;
import com.memecommerce.inventory.infra.repository.InventoryTxnRepositoryImplV1;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.repository.InventoryAtomicRepositoryV1;
import com.memecommerce.inventory.port.repository.InventoryCrudRepositoryV1;
import com.memecommerce.inventory.port.repository.InventoryTxnRepositoryV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class InventoryWiring {
  private InventoryWiring() {}

  private static final String INVENTORY_TABLE =
      Optional.ofNullable(System.getenv("INVENTORY_TABLE"))
          .orElse("memecommerce-inventory");

  private static final Clock CLOCK = Clock.systemUTC();

  public static DynamoDbClient dynamoDbClient() {
    return AwsClients.DDB;
  }

  public static DynamoDbEnhancedClient enhancedClient() {
    return AwsClients.ENH;
  }

  private static volatile InventoryFactory cachedFactory;

  private static volatile InventoryQueryOutboundPortV1 cachedQueryPort;
  private static volatile InventoryCommandOutboundPortV1 cachedCommandPort;
  private static volatile InventoryCrudRepositoryV1 cachedCrudRepo;
  private static volatile InventoryAtomicRepositoryV1 cachedAtomicRepo;
  private static volatile InventoryTxnRepositoryV1 cachedTxnRepo;

  public static InventoryFactory useFactory() {
    InventoryFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedFactory != null) return cachedFactory;

      cachedFactory = new InventoryFactory(CLOCK);
      return cachedFactory;
    }
  }

  public static InventoryCommandOutboundPortV1 useCommandOutboundPort() {
    InventoryCommandOutboundPortV1 local = cachedCommandPort;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedCommandPort != null) return cachedCommandPort;

      cachedCommandPort = new InventoryCommandOutboundPortImplV1(useTxnRepo());
      return cachedCommandPort;
    }
  }

  public static InventoryQueryOutboundPortV1 useQueryOutboundPort() {
    InventoryQueryOutboundPortV1 local = cachedQueryPort;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedQueryPort != null) return cachedQueryPort;

      cachedQueryPort =
          new InventoryQueryOutboundPortImplV1(useFactory(), useCrudRepo(), useAtomicRepo());
      return cachedQueryPort;
    }
  }

  public static InventoryAtomicRepositoryV1 useAtomicRepo() {
    InventoryAtomicRepositoryV1 local = cachedAtomicRepo;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedAtomicRepo != null) return cachedAtomicRepo;

      cachedAtomicRepo =
          new InventoryAtomicRepositoryImplV1(dynamoDbClient(), INVENTORY_TABLE);
      return cachedAtomicRepo;
    }
  }

  public static InventoryCrudRepositoryV1 useCrudRepo() {
    InventoryCrudRepositoryV1 local = cachedCrudRepo;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedCrudRepo != null) return cachedCrudRepo;

      cachedCrudRepo =
          new InventoryCrudRepositoryImplV1(enhancedClient(), INVENTORY_TABLE);
      return cachedCrudRepo;
    }
  }


  public static InventoryTxnRepositoryV1 useTxnRepo() {
    InventoryTxnRepositoryV1 local = cachedTxnRepo;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedTxnRepo != null) return cachedTxnRepo;

      cachedTxnRepo =
          new InventoryTxnRepositoryImplV1(dynamoDbClient(), INVENTORY_TABLE);
      return cachedTxnRepo;
    }
  }
}
