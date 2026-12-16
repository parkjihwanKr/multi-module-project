package com.memecommerce.commerce.catalog.wiring.schedule.event;

import com.memecommerce.commerce.catalog.app.schedule.event.CommerceCatalogSaleScheduleApplicationServiceImplV1;
import com.memecommerce.commerce.catalog.contract.app.CommerceCatalogSaleScheduleApplicationServiceV1;
import com.memecommerce.commerce.catalog.infra.schedule.event.repository.CommerceCatalogSaleScheduleDdbAdapterV1;
import com.memecommerce.commerce.catalog.infra.schedule.event.service.CommerceCatalogSaleScheduleServiceImplV1;
import com.memecommerce.commerce.catalog.infra.schedule.event.service.CommerceCatalogSaleScheduleServiceV1;
import com.memecommerce.emoji.wiring.export.EmojiExportWiring;
import com.memecommerce.memeemoji.wiring.export.MemeEmojiExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.product.wiring.export.ProductExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CommerceCatalogScheduleEventWiring {
  private CommerceCatalogScheduleEventWiring(){}
  private static final String COMMERCE_CATALOG_TABLE
      = Optional.ofNullable(System.getenv("CATALOG_TABLE"))
      .or(() -> Optional.ofNullable(System.getenv("COMMERCE_CATALOG_TABLE")))
      .orElse("memeowhub-commerce-catalog-dev");
  private static final LazyWiring<CommerceCatalogSaleScheduleApplicationServiceV1>
      cachedApplicationService = new LazyWiring<>(CommerceCatalogScheduleEventWiring.class);
  private static final LazyWiring<CommerceCatalogSaleScheduleServiceV1> cachedService =
      new LazyWiring<>(CommerceCatalogScheduleEventWiring.class);
  private static final LazyWiring<CommerceCatalogSaleScheduleDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(CommerceCatalogScheduleEventWiring.class);
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static CommerceCatalogSaleScheduleApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new CommerceCatalogSaleScheduleApplicationServiceImplV1(
              service(dynamoDbClient),
              () -> ProductExportWiring.commandOutboundPort(dynamoDbClient),
              () -> EmojiExportWiring.commandOutboundPort(dynamoDbClient),
              () -> MemeEmojiExportWiring.commandOutboundPort(dynamoDbClient));
        });
  }

  private static CommerceCatalogSaleScheduleServiceV1 service(DynamoDbClient dynamoDbClient) {
    return cachedService.get(
        () -> new CommerceCatalogSaleScheduleServiceImplV1(adapter(dynamoDbClient), clock()));
  }

  private static CommerceCatalogSaleScheduleDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () -> new CommerceCatalogSaleScheduleDdbAdapterV1(dynamoDbClient, COMMERCE_CATALOG_TABLE));
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
