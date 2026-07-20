package com.memecommerce.inventory.wiring.export;

import com.memecommerce.inventory.infra.export.repository.InventoryQueryRepositoryImplV1;
import com.memecommerce.inventory.infra.export.service.InventoryQueryOutboundPortImplV1;
import com.memecommerce.inventory.infra.export.validator.InventoryOutboundValidator;
import com.memecommerce.inventory.port.export.service.InventoryQueryOutboundPortV1;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class InventoryExportWiring {
  private InventoryExportWiring(){}

  private static final String INVENTORY_TABLE
      = Optional.ofNullable(System.getenv("INVENTORY_TABLE"))
      .orElse("memeowhub-inventories-dev");
  private static volatile InventoryQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile InventoryQueryRepositoryImplV1 cachedRepository;
  private static volatile InventoryOutboundValidator cachedValidator;
  public static InventoryQueryOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient){
    InventoryQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) {
      return local;
    }
    synchronized (InventoryExportWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new InventoryQueryOutboundPortImplV1(repository(dynamoDbClient));
      }
      return cachedQueryOutboundPort;
    }
  }

  private static InventoryQueryRepositoryImplV1 repository(DynamoDbClient dynamoDbClient) {
    InventoryQueryRepositoryImplV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (InventoryExportWiring.class) {
      if (cachedRepository != null) return cachedRepository;
      cachedRepository = new InventoryQueryRepositoryImplV1(dynamoDbClient, INVENTORY_TABLE, validator());
      return cachedRepository;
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
