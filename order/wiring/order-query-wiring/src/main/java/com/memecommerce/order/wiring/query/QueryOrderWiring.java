package com.memecommerce.order.wiring.query;

import com.memecommerce.order.app.query.GetOrderApplicationServiceImplV1;
import com.memecommerce.order.app.query.policy.GetOrderPolicyImplV1;
import com.memecommerce.order.contract.app.GetOrderApplicationServiceV1;
import com.memecommerce.order.infra.query.repository.OrderQueryRepositoryV1;
import com.memecommerce.order.infra.query.service.OrderQueryServiceImplV1;
import com.memecommerce.order.infra.query.validator.OrderQueryValidator;
import com.memecommerce.order.port.query.service.OrderQueryServiceV1;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class QueryOrderWiring {
  private QueryOrderWiring(){}
  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile GetOrderApplicationServiceV1 cachedApplicationService;
  private static volatile OrderQueryServiceV1 cachedService;
  private static volatile OrderQueryRepositoryV1 cachedRepository;
  private static volatile OrderQueryValidator cachedValidator;

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (QueryOrderWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(Region.of(Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2")))
                .httpClient(ddbHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (QueryOrderWiring.class) {
      if (cachedDdbHttpClient == null) {
        cachedDdbHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build();
      }
      return cachedDdbHttpClient;
    }
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }

  public static GetOrderApplicationServiceV1 applicationService(){
    GetOrderApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;
    synchronized (QueryOrderWiring.class) {
      if (cachedApplicationService == null)
        cachedApplicationService = new GetOrderApplicationServiceImplV1(
            service(), new GetOrderPolicyImplV1()
        );
      return cachedApplicationService;
    }
  }
  
  public static OrderQueryServiceV1 service(){
    OrderQueryServiceV1 local = cachedService;
    if (local != null) return local;
    synchronized (QueryOrderWiring.class) {
      if (cachedService == null)
        cachedService = new OrderQueryServiceImplV1(
            repository()
        );
      return cachedService;
    }
  }

  private static OrderQueryRepositoryV1 repository() {
    OrderQueryRepositoryV1 local = cachedRepository;
    if (local != null) return local;
    synchronized (QueryOrderWiring.class) {
      if (cachedRepository == null)
        cachedRepository = new OrderQueryRepositoryV1(
          ddbClient(), ORDERS_TABLE, validator()
        );
      return cachedRepository;
    }
  }

  private static OrderQueryValidator validator() {
    OrderQueryValidator local = cachedValidator;
    if (local != null) return local;
    synchronized (QueryOrderWiring.class) {
      if (cachedValidator == null)
        cachedValidator = new OrderQueryValidator();
      return cachedValidator;
    }
  }
}
