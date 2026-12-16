package com.memecommerce.inventory.wiring.export;

import com.memecommerce.inventory.infra.export.repository.InventoryCommandOutboundAdapterV1;
import com.memecommerce.inventory.infra.export.repository.InventoryOrderTxnDdbAdapterV1;
import com.memecommerce.inventory.infra.export.repository.InventoryQueryOutboundAdapterV1;
import com.memecommerce.inventory.infra.export.service.InventoryCommandOutboundPortImplV1;
import com.memecommerce.inventory.infra.export.service.InventoryOrderTxnOutboundPortImplV1;
import com.memecommerce.inventory.infra.export.service.InventoryQueryOutboundPortImplV1;
import com.memecommerce.inventory.infra.export.validator.InventoryOutboundValidator;
import com.memecommerce.inventory.port.export.service.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.service.InventoryOrderTxnOutboundPortV1;
import com.memecommerce.inventory.port.export.service.InventoryQueryOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class InventoryExportWiring {
  private InventoryExportWiring(){}

  public static InventoryOrderTxnOutboundPortV1
      orderTxnOutboundPort(DynamoDbClient ddb) {
    return new InventoryOrderTxnOutboundPortImplV1(
        new InventoryOrderTxnDdbAdapterV1(ddb,
            INVENTORY_TABLE, System.getenv("BURST_INVENTORY_TABLE"), System.getenv("GENERAL_INVENTORY_TABLE")));
  }


  private static final String INVENTORY_TABLE
      = Optional.ofNullable(System.getenv("INVENTORY_TABLE"))
      .orElse("memeowhub-inventory-dev");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<InventoryQueryOutboundPortV1> cachedQueryOutboundPort =
      new LazyWiring<>(InventoryExportWiring.class);
  private static final LazyWiring<InventoryCommandOutboundPortV1> cachedCommandOutboundPort =
      new LazyWiring<>(InventoryExportWiring.class);
  private static final LazyWiring<InventoryQueryOutboundAdapterV1> cachedRepository =
      new LazyWiring<>(InventoryExportWiring.class);
  private static final LazyWiring<InventoryCommandOutboundAdapterV1> cachedAtomicRepository =
      new LazyWiring<>(InventoryExportWiring.class);
  private static final LazyWiring<InventoryOutboundValidator> cachedValidator =
      new LazyWiring<>(InventoryExportWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static InventoryQueryOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return cachedQueryOutboundPort.get(
        () -> new InventoryQueryOutboundPortImplV1(adapter(dynamoDbClient)));
  }

  public static InventoryCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient) {
    return cachedCommandOutboundPort.get(
        () -> new InventoryCommandOutboundPortImplV1(clock(), commandAdapter(dynamoDbClient)));
  }

  private static InventoryQueryOutboundAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    return cachedRepository.get(
        () -> new InventoryQueryOutboundAdapterV1(dynamoDbClient, INVENTORY_TABLE, validator()));
  }

  private static InventoryCommandOutboundAdapterV1 commandAdapter(DynamoDbClient dynamoDbClient) {
    return cachedAtomicRepository.get(
        () -> new InventoryCommandOutboundAdapterV1(dynamoDbClient, INVENTORY_TABLE, validator()));
  }

  private static InventoryOutboundValidator validator() {
    return cachedValidator.get(() -> new InventoryOutboundValidator());
  }
}
