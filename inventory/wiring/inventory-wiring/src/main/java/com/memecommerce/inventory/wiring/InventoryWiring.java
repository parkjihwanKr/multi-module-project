package com.memecommerce.inventory.wiring;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.inventory.domain.factory.InventoryFactory;
import com.memecommerce.inventory.infra.export.InventoryCommandOutboundPortImplV1;
import com.memecommerce.inventory.infra.export.InventoryQueryOutboundPortImplV1;
import com.memecommerce.inventory.infra.repository.InventoryAtomicRepositoryImplV1;
import com.memecommerce.inventory.infra.repository.InventoryQueryRepositoryImplV1;
import com.memecommerce.inventory.infra.repository.InventoryTxnRepositoryImplV1;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.repository.InventoryAtomicRepositoryV1;
import com.memecommerce.inventory.port.repository.InventoryQueryRepositoryV1;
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

  private static volatile Clock cachedClock;
  private static volatile InventoryFactory cachedInventoryFactory;

  private static volatile InventoryQueryOutboundPortV1 cachedInventoryQueryOutboundPort;
  private static volatile InventoryCommandOutboundPortV1 cachedInventoryCommandOutboundPort;
  private static volatile InventoryQueryRepositoryV1 cachedInventoryQueryRepository;
  private static volatile InventoryAtomicRepositoryV1 cachedInventoryAtomicRepository;
  private static volatile InventoryTxnRepositoryV1 cachedInventoryTxnRepository;

  public static DynamoDbClient dynamoDbClient() {
    return AwsClients.DDB;
  }

  public static DynamoDbEnhancedClient enhancedClient() {
    return AwsClients.ENH;
  }

  public static Clock clock() {
    Clock local = cachedClock;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedClock == null) cachedClock = Clock.systemUTC();
      return cachedClock;
    }
  }

  public static InventoryFactory inventoryFactory() {
    InventoryFactory local = cachedInventoryFactory;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedInventoryFactory == null) {
        cachedInventoryFactory = new InventoryFactory(clock());
      }
      return cachedInventoryFactory;
    }
  }

  public static InventoryCommandOutboundPortV1 inventoryCommandOutboundPort() {
    InventoryCommandOutboundPortV1 local = cachedInventoryCommandOutboundPort;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedInventoryCommandOutboundPort == null) {
        cachedInventoryCommandOutboundPort =
            new InventoryCommandOutboundPortImplV1(
                inventoryFactory(),
                inventoryQueryRepository(),
                inventoryAtomicRepository());
      }
      return cachedInventoryCommandOutboundPort;
    }
  }

  public static InventoryQueryOutboundPortV1 inventoryQueryOutboundPort() {
    InventoryQueryOutboundPortV1 local = cachedInventoryQueryOutboundPort;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedInventoryQueryOutboundPort == null) {
        cachedInventoryQueryOutboundPort =
            new InventoryQueryOutboundPortImplV1(inventoryQueryRepository());
      }
      return cachedInventoryQueryOutboundPort;
    }
  }

  public static InventoryAtomicRepositoryV1 inventoryAtomicRepository() {
    InventoryAtomicRepositoryV1 local = cachedInventoryAtomicRepository;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedInventoryAtomicRepository == null) {
        cachedInventoryAtomicRepository =
            new InventoryAtomicRepositoryImplV1(dynamoDbClient(), INVENTORY_TABLE);
      }
      return cachedInventoryAtomicRepository;
    }
  }

  public static InventoryQueryRepositoryV1 inventoryQueryRepository() {
    InventoryQueryRepositoryV1 local = cachedInventoryQueryRepository;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedInventoryQueryRepository == null) {
        cachedInventoryQueryRepository =
            new InventoryQueryRepositoryImplV1(enhancedClient(), INVENTORY_TABLE);
      }
      return cachedInventoryQueryRepository;
    }
  }

  public static InventoryTxnRepositoryV1 inventoryTxnRepository() {
    InventoryTxnRepositoryV1 local = cachedInventoryTxnRepository;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedInventoryTxnRepository == null) {
        cachedInventoryTxnRepository =
            new InventoryTxnRepositoryImplV1(dynamoDbClient(), INVENTORY_TABLE);
      }
      return cachedInventoryTxnRepository;
    }
  }
}
