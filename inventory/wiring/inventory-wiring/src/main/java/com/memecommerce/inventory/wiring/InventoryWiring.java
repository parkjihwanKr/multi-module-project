package com.memecommerce.inventory.wiring;

import com.memecommerce.inventory.infra.repository.InventoryAtomicRepositoryImplV1;
import com.memecommerce.inventory.infra.service.InventoryCommandServiceV1;
import com.memecommerce.inventory.infra.validator.InventoryValidator;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class InventoryWiring {
  private InventoryWiring() {}
  private static final String INVENTORY_TABLE =
      Optional.ofNullable(System.getenv("INVENTORY_TABLE"))
          .orElse("memeowhub-inventories");
  private static volatile InventoryCommandServiceV1 cachedInventoryCommandOutboundPort;
  private static volatile InventoryAtomicRepositoryImplV1 cachedInventoryAtomicRepository;
  private static volatile InventoryValidator cachedInventoryValidator;

  public static DynamoDbClient dynamoDbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static InventoryValidator inventoryValidator() {
    InventoryValidator local = cachedInventoryValidator;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedInventoryValidator == null) cachedInventoryValidator = new InventoryValidator();
      return cachedInventoryValidator;
    }
  }

  public static InventoryCommandServiceV1 commandService() {
    InventoryCommandServiceV1 local = cachedInventoryCommandOutboundPort;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedInventoryCommandOutboundPort == null) {
        cachedInventoryCommandOutboundPort =
            new InventoryCommandServiceV1(
                clock(), atomicRepository());
      }
      return cachedInventoryCommandOutboundPort;
    }
  }

  public static InventoryAtomicRepositoryImplV1 atomicRepository() {
    InventoryAtomicRepositoryImplV1 local = cachedInventoryAtomicRepository;
    if (local != null) return local;

    synchronized (InventoryWiring.class) {
      if (cachedInventoryAtomicRepository == null) {
        cachedInventoryAtomicRepository =
            new InventoryAtomicRepositoryImplV1(
                dynamoDbClient(), INVENTORY_TABLE, inventoryValidator());
      }
      return cachedInventoryAtomicRepository;
    }
  }
}
