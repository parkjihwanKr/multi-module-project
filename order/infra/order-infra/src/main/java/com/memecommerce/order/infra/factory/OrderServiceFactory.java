package com.memecommerce.order.infra.factory;

import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.repository.OrderRepositoryImplV1;
import com.memecommerce.order.infra.service.OrderServiceImplV1;
import com.memecommerce.order.port.factory.OrderMessageFactoryV1;
import com.memecommerce.order.port.repository.OrderRepositoryV1;
import com.memecommerce.order.port.service.OrderQueueServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import java.net.URI;
import java.time.Clock;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

@Slf4j
public class OrderServiceFactory {
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("ORDERS_TABLE"))
      .orElse("memecommerce-orders");
  private static final String ENV_REGION
      = Optional.ofNullable(System.getenv("AWS_REGION"))
      .orElse("ap-northeast-2");
  private static final String ENV_ENDPOINT
      = System.getenv("DYNAMO_ENDPOINT");

  private static volatile OrderServiceV1 SINGLETON;

  private OrderServiceFactory() {
    log.info("[OrderServiceFactory] region={} table={} endpoint={}",
        ENV_REGION, ENV_TABLE, ENV_ENDPOINT);
  }

  public static OrderServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (OrderServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build(defaultEnhanced(), ENV_TABLE, Clock.systemUTC());
        }
      }
    }
    return SINGLETON;
  }

  private static OrderServiceV1 build(
      DynamoDbEnhancedClient enhanced, String tableName, Clock clock) {
    OrderRepositoryV1 repo = new OrderRepositoryImplV1(enhanced, tableName);
    OrderFactory orderFactory = new OrderFactory(clock);
    OrderMessageFactoryV1 orderMessageFactory = new OrderMessageFactoryImplV1();
    OrderQueueServiceV1 orderQueueService = OrderQueueServiceFactory.fromEnv();

    return new OrderServiceImplV1(
        orderFactory, orderMessageFactory, orderQueueService, repo);
  }

  private static DynamoDbEnhancedClient defaultEnhanced() {
    var ddbBuilder = DynamoDbClient.builder()
        .region(Region.of(ENV_REGION))
        .credentialsProvider(DefaultCredentialsProvider.create());

    if (ENV_ENDPOINT != null && !ENV_ENDPOINT.isBlank()) {
      ddbBuilder.endpointOverride(URI.create(ENV_ENDPOINT));
    }
    return DynamoDbEnhancedClient.builder()
        .dynamoDbClient(ddbBuilder.build())
        .build();
  }
}
