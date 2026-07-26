package com.memecommerce.product.wiring.consumer.event;

import com.memecommerce.commerce.catalog.wiring.outbox.export.CommerceCatalogOutboxExportWiring;
import com.memecommerce.notification.wiring.export.NotificationExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.product.app.consumer.event.ProductConsumerEventApplicationServiceImplV1;
import com.memecommerce.product.app.consumer.event.ProductSaleScheduleApplicationServiceImplV1;
import com.memecommerce.product.contract.app.ProductConsumerEventApplicationServiceV1;
import com.memecommerce.product.contract.app.ProductSaleScheduleApplicationServiceV1;
import com.memecommerce.product.infra.consumer.event.repository.ProductConsumerEventDdbAdapterV1;
import com.memecommerce.product.infra.consumer.event.repository.ProductSaleScheduleDdbAdapterV1;
import com.memecommerce.product.infra.consumer.event.service.ProductConsumerEventServiceImplV1;
import com.memecommerce.product.infra.consumer.event.service.ProductSaleScheduleCommandServiceImplV1;
import com.memecommerce.product.port.consumer.event.service.ProductConsumerEventServiceV1;
import com.memecommerce.product.port.consumer.event.service.ProductSaleScheduleCommandServiceV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ProductConsumerEventWiring {
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final String PRODUCT_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("PRODUCTS_OUTBOX_TABLE"))
      .orElse("memeowhub-products-outbox");
  private static final String PRODUCTS_TABLE = Optional.ofNullable(System.getenv("PRODUCTS_TABLE"))
      .orElse("memeowhub-products-dev");
  private static volatile ProductConsumerEventApplicationServiceV1 cachedApplicationService;
  private static volatile ProductSaleScheduleApplicationServiceV1 cachedSaleScheduleApplicationService;
  private static volatile ProductConsumerEventServiceV1 cachedService;
  private static volatile ProductSaleScheduleCommandServiceV1 cachedSaleScheduleCommandService;
  private static volatile ProductConsumerEventDdbAdapterV1 cachedDdbAdapter;
  private static volatile ProductSaleScheduleDdbAdapterV1 cachedSaleScheduleDdbAdapter;

  private ProductConsumerEventWiring() {
  }

  public static ProductConsumerEventApplicationServiceV1 applicationService() {
    ProductConsumerEventApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (ProductConsumerEventWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;
      DynamoDbClient dynamoDbClient = ddbClient();
      cachedApplicationService =
          new ProductConsumerEventApplicationServiceImplV1(
              service(dynamoDbClient),
              NotificationExportWiring.outboundPort(dynamoDbClient),
              () -> CommerceCatalogOutboxExportWiring.outboundPort(dynamoDbClient));
      return cachedApplicationService;
    }
  }

  public static ProductSaleScheduleApplicationServiceV1 saleScheduleApplicationService() {
    ProductSaleScheduleApplicationServiceV1 local = cachedSaleScheduleApplicationService;
    if (local != null) return local;

    synchronized (ProductConsumerEventWiring.class) {
      if (cachedSaleScheduleApplicationService == null) {
        cachedSaleScheduleApplicationService =
            new ProductSaleScheduleApplicationServiceImplV1(saleScheduleCommandService(ddbClient()));
      }
      return cachedSaleScheduleApplicationService;
    }
  }

  private static ProductConsumerEventServiceV1 service(DynamoDbClient dynamoDbClient) {
    ProductConsumerEventServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (ProductConsumerEventWiring.class) {
      if (cachedService != null) return cachedService;
      cachedService =
          new ProductConsumerEventServiceImplV1(
              ddbAdapter(dynamoDbClient),
              UTC_CLOCK);
      return cachedService;
    }
  }

  private static ProductSaleScheduleCommandServiceV1 saleScheduleCommandService(
      DynamoDbClient dynamoDbClient) {
    ProductSaleScheduleCommandServiceV1 local = cachedSaleScheduleCommandService;
    if (local != null) return local;

    synchronized (ProductConsumerEventWiring.class) {
      if (cachedSaleScheduleCommandService == null) {
        cachedSaleScheduleCommandService = new ProductSaleScheduleCommandServiceImplV1(
            saleScheduleDdbAdapter(dynamoDbClient), UTC_CLOCK);
      }
      return cachedSaleScheduleCommandService;
    }
  }

  private static ProductSaleScheduleDdbAdapterV1 saleScheduleDdbAdapter(DynamoDbClient dynamoDbClient) {
    ProductSaleScheduleDdbAdapterV1 local = cachedSaleScheduleDdbAdapter;
    if (local != null) return local;

    synchronized (ProductConsumerEventWiring.class) {
      if (cachedSaleScheduleDdbAdapter == null) {
        cachedSaleScheduleDdbAdapter =
            new ProductSaleScheduleDdbAdapterV1(dynamoDbClient, PRODUCTS_TABLE);
      }
      return cachedSaleScheduleDdbAdapter;
    }
  }

  private static ProductConsumerEventDdbAdapterV1 ddbAdapter(DynamoDbClient dynamoDbClient) {
    ProductConsumerEventDdbAdapterV1 local = cachedDdbAdapter;
    if (local != null) return local;

    synchronized (ProductConsumerEventWiring.class) {
      if (cachedDdbAdapter != null) return cachedDdbAdapter;
      cachedDdbAdapter =
          new ProductConsumerEventDdbAdapterV1(dynamoDbClient, PRODUCT_OUTBOX_TABLE);
      return cachedDdbAdapter;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
