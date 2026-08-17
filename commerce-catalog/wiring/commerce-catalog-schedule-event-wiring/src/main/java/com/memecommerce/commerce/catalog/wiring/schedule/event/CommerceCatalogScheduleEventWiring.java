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
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CommerceCatalogScheduleEventWiring {
  private CommerceCatalogScheduleEventWiring(){}
  private static final String COMMERCE_CATALOG_TABLE
      = Optional.ofNullable(System.getenv("CATALOG_TABLE"))
      .or(() -> Optional.ofNullable(System.getenv("COMMERCE_CATALOG_TABLE")))
      .orElse("memeowhub-commerce-catalog-dev");
  private static volatile CommerceCatalogSaleScheduleApplicationServiceV1 cachedApplicationService;
  private static volatile CommerceCatalogSaleScheduleServiceV1 cachedService;
  private static volatile CommerceCatalogSaleScheduleDdbAdapterV1 cachedAdapter;
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }
  public static CommerceCatalogSaleScheduleApplicationServiceV1 applicationService(){
    CommerceCatalogSaleScheduleApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;
    synchronized (CommerceCatalogScheduleEventWiring.class) {
      if (cachedApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedApplicationService
            = new CommerceCatalogSaleScheduleApplicationServiceImplV1(
            service(dynamoDbClient),
            () -> ProductExportWiring.commandOutboundPort(dynamoDbClient),
            () -> EmojiExportWiring.commandOutboundPort(dynamoDbClient),
            () -> MemeEmojiExportWiring.commandOutboundPort(dynamoDbClient)
        );
      }
      return cachedApplicationService;
    }
  }

  private static CommerceCatalogSaleScheduleServiceV1 service(DynamoDbClient dynamoDbClient){
    CommerceCatalogSaleScheduleServiceV1 local = cachedService;
    if (local != null) return local;
    synchronized (CommerceCatalogScheduleEventWiring.class) {
      if (cachedService == null) cachedService = new CommerceCatalogSaleScheduleServiceImplV1(
          adapter(dynamoDbClient), clock()
      );
      return cachedService;
    }
  }

  private static CommerceCatalogSaleScheduleDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient){
    CommerceCatalogSaleScheduleDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;
    synchronized (CommerceCatalogScheduleEventWiring.class) {
      if (cachedAdapter == null)
        cachedAdapter = new CommerceCatalogSaleScheduleDdbAdapterV1(
            dynamoDbClient, COMMERCE_CATALOG_TABLE);
      return cachedAdapter;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
