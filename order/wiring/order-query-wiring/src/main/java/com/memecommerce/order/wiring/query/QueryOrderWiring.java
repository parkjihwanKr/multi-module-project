package com.memecommerce.order.wiring.query;

import com.memecommerce.order.app.query.GetOrderApplicationServiceImplV1;
import com.memecommerce.order.app.query.policy.GetOrderPolicyImplV1;
import com.memecommerce.order.contract.app.GetOrderApplicationServiceV1;
import com.memecommerce.order.infra.query.repository.OrderQueryDdbAdapterV1;
import com.memecommerce.order.infra.query.service.OrderQueryServiceImplV1;
import com.memecommerce.order.infra.query.validator.OrderQueryValidator;
import com.memecommerce.order.port.query.service.OrderQueryServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class QueryOrderWiring {
  private QueryOrderWiring() {}

  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(QueryOrderWiring.class);
  private static final LazyWiring<GetOrderApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(QueryOrderWiring.class);
  private static final LazyWiring<OrderQueryServiceV1> cachedService =
      new LazyWiring<>(QueryOrderWiring.class);
  private static final LazyWiring<OrderQueryDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(QueryOrderWiring.class);
  private static final LazyWiring<OrderQueryValidator> cachedValidator =
      new LazyWiring<>(QueryOrderWiring.class);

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

  public static GetOrderApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () ->
            new GetOrderApplicationServiceImplV1(service(ddbClient()), new GetOrderPolicyImplV1()));
  }

  public static OrderQueryServiceV1 service(DynamoDbClient dynamoDbClient) {
    return cachedService.get(() -> new OrderQueryServiceImplV1(repository(dynamoDbClient)));
  }

  private static OrderQueryDdbAdapterV1 repository(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () -> new OrderQueryDdbAdapterV1(dynamoDbClient, ORDERS_TABLE, validator()));
  }

  private static OrderQueryValidator validator() {
    return cachedValidator.get(() -> new OrderQueryValidator());
  }
}
