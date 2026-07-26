package com.memecommerce.inventory.wiring.export;

import com.memecommerce.inventory.infra.export.repository.InventoryCommandOutboundAdapterV1;
import com.memecommerce.inventory.infra.export.repository.InventoryQueryOutboundAdapterV1;
import com.memecommerce.inventory.infra.export.service.InventoryCommandOutboundPortImplV1;
import com.memecommerce.inventory.infra.export.service.InventoryQueryOutboundPortImplV1;
import com.memecommerce.inventory.infra.export.validator.InventoryOutboundValidator;
import com.memecommerce.inventory.port.export.service.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.service.InventoryQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class InventoryExportWiring {
  private InventoryExportWiring(){}

  private static final String INVENTORY_TABLE
      = Optional.ofNullable(System.getenv("INVENTORY_TABLE"))
      .orElse("memeowhub-inventories-dev");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile InventoryQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile InventoryCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile InventoryQueryOutboundAdapterV1 cachedRepository;
  private static volatile InventoryCommandOutboundAdapterV1 cachedAtomicRepository;
  private static volatile InventoryOutboundValidator cachedValidator;
  private static Clock clock() {
    return UTC_CLOCK;
  }
  public static InventoryQueryOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient){
    InventoryQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) {
      return local;
    }
    synchronized (InventoryExportWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new InventoryQueryOutboundPortImplV1(adapter(dynamoDbClient));
      }
      return cachedQueryOutboundPort;
    }
  }

  public static InventoryCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient){
    InventoryCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) {
      return local;
    }
    synchronized (InventoryExportWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort = new InventoryCommandOutboundPortImplV1(
            clock(), commandAdapter(dynamoDbClient));
      }
      return cachedCommandOutboundPort;
    }
  }

  private static InventoryQueryOutboundAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    InventoryQueryOutboundAdapterV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (InventoryExportWiring.class) {
      if (cachedRepository != null) return cachedRepository;
      cachedRepository = new InventoryQueryOutboundAdapterV1(dynamoDbClient, INVENTORY_TABLE, validator());
      return cachedRepository;
    }
  }

  private static InventoryCommandOutboundAdapterV1 commandAdapter(DynamoDbClient dynamoDbClient) {
    InventoryCommandOutboundAdapterV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (InventoryExportWiring.class) {
      if (cachedAtomicRepository != null) return cachedAtomicRepository;
      cachedAtomicRepository = new InventoryCommandOutboundAdapterV1(dynamoDbClient, INVENTORY_TABLE, validator());
      return cachedAtomicRepository;
    }
  }

  private static InventoryOutboundValidator validator() {
    InventoryOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (InventoryExportWiring.class) {
      if (cachedValidator != null) return cachedValidator;
      cachedValidator = new InventoryOutboundValidator();
      return cachedValidator;
    }
  }

}
