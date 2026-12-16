package com.memecommerce.order.wiring;

import com.memecommerce.order.app.DeleteOrderApplicationServiceImplV1;
import com.memecommerce.order.app.policy.DeleteRestoreOrderPolicyImplV1;
import com.memecommerce.order.contract.app.DeleteOrderApplicationServiceV1;
import com.memecommerce.order.infra.repository.OrderCommandDdbAdapterV1;
import com.memecommerce.order.infra.repository.OrderQueryDdbAdapterV1;
import com.memecommerce.order.infra.repository.OrderTxnDdbAdapterV1;
import com.memecommerce.order.infra.service.OrderCommandServiceImplV1;
import com.memecommerce.order.infra.validator.OrderValidator;

import com.memecommerce.order.infra.repository.OrderTxnDdbAdapterV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.wiring.query.QueryOrderWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class OrderWiring {
  private OrderWiring() {}

  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<OrderQueryDdbAdapterV1> cachedCrudRepo =
      new LazyWiring<>(OrderWiring.class);
  private static final LazyWiring<OrderCommandDdbAdapterV1> cachedAtomicRepo =
      new LazyWiring<>(OrderWiring.class);
  private static final LazyWiring<OrderTxnDdbAdapterV1> cachedTxnRepo =
      new LazyWiring<>(OrderWiring.class);
  private static final LazyWiring<OrderValidator> cachedValidator =
      new LazyWiring<>(OrderWiring.class);
  private static final LazyWiring<OrderCommandServiceV1> cachedCommandService =
      new LazyWiring<>(OrderWiring.class);
  private static final LazyWiring<DeleteOrderApplicationServiceV1>
      cachedDeleteRestoreApplicationService = new LazyWiring<>(OrderWiring.class);
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(OrderWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    return cachedDdbHttpClient.get(
        () ->
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build());
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }

  private static OrderTxnDdbAdapterV1 txnAdapter(DynamoDbClient dynamoDbClient) {
    return cachedTxnRepo.get(
        () ->
            new OrderTxnDdbAdapterV1(
                dynamoDbClient, ORDERS_TABLE, OUTBOX_ORDERS_TABLE, validator()));
  }

  private static OrderValidator validator() {
    return cachedValidator.get(() -> new OrderValidator());
  }

  private static OrderQueryDdbAdapterV1 orderCrudRepository() {
    return cachedCrudRepo.get(
        () -> new OrderQueryDdbAdapterV1(ddbClient(), ORDERS_TABLE, validator()));
  }

  private static OrderCommandDdbAdapterV1 commandAdapter(DynamoDbClient dynamoDbClient) {
    return cachedAtomicRepo.get(
        () -> new OrderCommandDdbAdapterV1(ORDERS_TABLE, dynamoDbClient, validator()));
  }

  private static OrderCommandServiceV1 commandService(DynamoDbClient dynamoDbClient) {
    return cachedCommandService.get(
        () ->
            new OrderCommandServiceImplV1(
                clock(), commandAdapter(dynamoDbClient), txnAdapter(dynamoDbClient)));
  }

  public static DeleteOrderApplicationServiceV1 deleteRestoreApplicationService() {
    return cachedDeleteRestoreApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new DeleteOrderApplicationServiceImplV1(
              UserExportWiring.useOutboundPort(dynamoDbClient),
              QueryOrderWiring.service(dynamoDbClient),
              new DeleteRestoreOrderPolicyImplV1(),
              commandService(dynamoDbClient));
        });
  }
}
