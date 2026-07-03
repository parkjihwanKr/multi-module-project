package com.memecommerce.order.wiring.refund;

import com.memecommerce.order.app.refund.RefundOrderApplicationServiceImplV1;
import com.memecommerce.order.app.refund.policy.RefundOrderPolicyImplV1;
import com.memecommerce.order.contract.app.RefundOrderApplicationServiceV1;
import com.memecommerce.order.infra.refund.repository.RefundOrderRepositoryV1;
import com.memecommerce.order.infra.refund.service.RefundOrderServiceImplV1;
import com.memecommerce.order.infra.refund.validator.RefundOrderValidator;
import com.memecommerce.order.port.refund.service.RefundOrderServiceV1;
import com.memecommerce.order.wiring.query.QueryOrderWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class RefundOrderWiring {
  private RefundOrderWiring(){}
  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile SdkHttpClient cachedHttp;
  private static volatile DynamoDbClient cachedDdb;
  private static volatile RefundOrderApplicationServiceV1 cachedApplicationService;
  private static volatile RefundOrderServiceV1 cachedService;
  private static volatile RefundOrderRepositoryV1 cachedRepository;
  private static volatile RefundOrderValidator cachedValidator;
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static RefundOrderApplicationServiceV1 applicationService(){
    RefundOrderApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (RefundOrderApplicationServiceV1.class) {
      if (cachedApplicationService != null) return cachedApplicationService;
      cachedApplicationService = new RefundOrderApplicationServiceImplV1(
          new RefundOrderPolicyImplV1(),
          QueryOrderWiring.service(),
          service()
      );
      return cachedApplicationService;
    }
  }

  private static RefundOrderServiceV1 service(){
    RefundOrderServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (RefundOrderApplicationServiceV1.class) {
      if (cachedService != null) return cachedService;
      cachedService = new RefundOrderServiceImplV1(clock(), repository());
      return cachedService;
    }
  }

  private static Region region() {
    return Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));
  }

  private static SdkHttpClient httpClient() {
    SdkHttpClient local = cachedHttp;
    if (local != null) return local;
    synchronized (RefundOrderWiring.class) {
      if (cachedHttp == null) {
        cachedHttp =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(300))
                .socketTimeout(Duration.ofSeconds(3))
                .build();
      }
      return cachedHttp;
    }
  }

  private static DynamoDbClient ddb() {
    DynamoDbClient local = cachedDdb;
    if (local != null) return local;
    synchronized (RefundOrderWiring.class) {
      if (cachedDdb == null) {
        cachedDdb =
            DynamoDbClient.builder()
                .region(region())
                .httpClient(httpClient())
                .overrideConfiguration(
                    ClientOverrideConfiguration.builder()
                        .apiCallAttemptTimeout(Duration.ofMillis(800))
                        .apiCallTimeout(Duration.ofSeconds(3))
                        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
                        .build())
                .build();
      }
      return cachedDdb;
    }
  }

  private static RefundOrderRepositoryV1 repository(){
    RefundOrderRepositoryV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (RefundOrderApplicationServiceV1.class) {
      if (cachedRepository != null) return cachedRepository;
      cachedRepository = new RefundOrderRepositoryV1(
          ddb(), ORDERS_TABLE, OUTBOX_ORDERS_TABLE, validator());
      return cachedRepository;
    }
  }

  private static RefundOrderValidator validator(){
    RefundOrderValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (RefundOrderApplicationServiceV1.class) {
      if (cachedValidator != null) return cachedValidator;
      cachedValidator = new RefundOrderValidator();
      return cachedValidator;
    }
  }
}
