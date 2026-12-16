package com.memecommerce.product.wiring.consumer.event;

import com.memecommerce.notification.wiring.export.NotificationExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.product.app.consumer.event.ProductConsumerEventApplicationServiceImplV1;
import com.memecommerce.product.contract.app.ProductConsumerEventApplicationServiceV1;
import com.memecommerce.product.infra.consumer.event.repository.ProductConsumerEventDdbAdapterV1;
import com.memecommerce.product.infra.consumer.event.service.ProductConsumerEventServiceImplV1;
import com.memecommerce.product.port.consumer.event.service.ProductConsumerEventServiceV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ProductConsumerEventWiring {
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final String PRODUCT_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("PRODUCTS_OUTBOX_TABLE"))
          .orElse("memeowhub-products-outbox-dev");
  private static final LazyWiring<ProductConsumerEventApplicationServiceV1>
      cachedApplicationService = new LazyWiring<>(ProductConsumerEventWiring.class);
  private static final LazyWiring<ProductConsumerEventServiceV1> cachedService =
      new LazyWiring<>(ProductConsumerEventWiring.class);
  private static final LazyWiring<ProductConsumerEventDdbAdapterV1> cachedDdbAdapter =
      new LazyWiring<>(ProductConsumerEventWiring.class);

  private ProductConsumerEventWiring() {}

  public static ProductConsumerEventApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new ProductConsumerEventApplicationServiceImplV1(
              service(dynamoDbClient), NotificationExportWiring.outboundPort(dynamoDbClient));
        });
  }

  private static ProductConsumerEventServiceV1 service(DynamoDbClient dynamoDbClient) {
    return cachedService.get(
        () -> new ProductConsumerEventServiceImplV1(ddbAdapter(dynamoDbClient), UTC_CLOCK));
  }

  private static ProductConsumerEventDdbAdapterV1 ddbAdapter(DynamoDbClient dynamoDbClient) {
    return cachedDdbAdapter.get(
        () -> new ProductConsumerEventDdbAdapterV1(dynamoDbClient, PRODUCT_OUTBOX_TABLE));
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
