package com.memecommerce.promotion.wiring.register;

import com.memecommerce.order.wiring.export.OrderExportWiring;
import com.memecommerce.promotion.app.register.RegisterPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.register.policy.RegisterPromotionPolicyImplV1;
import com.memecommerce.promotion.contract.app.RegisterPromotionApplicationServiceV1;
import com.memecommerce.promotion.domain.factory.PromotionFactory;
import com.memecommerce.promotion.infra.register.repository.RegisterPromotionRepositoryV1;
import com.memecommerce.promotion.infra.register.service.RegisterPromotionServiceImplV1;
import com.memecommerce.promotion.infra.register.validator.RegisterPromotionValidator;
import com.memecommerce.promotion.port.register.service.RegisterPromotionServiceV1;
import com.memecommerce.promotion.wiring.query.export.PromotionQueryExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class RegisterPromotionWiring {
  private RegisterPromotionWiring(){}
  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE"))
          .orElse("memeowhub-promotions");
  private static volatile RegisterPromotionApplicationServiceV1 cachedApplicationService;
  private static volatile RegisterPromotionServiceV1 cachedService;
  private static volatile PromotionFactory cachedFactory;
  private static volatile RegisterPromotionRepositoryV1 cachedRepository;
  private static volatile RegisterPromotionValidator cachedValidator;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }
  public static RegisterPromotionApplicationServiceV1 applicationService() {
    RegisterPromotionApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (RegisterPromotionWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService = new RegisterPromotionApplicationServiceImplV1(
            PromotionQueryExportWiring.queryService(ddbClient()),
            service(),
            new RegisterPromotionPolicyImplV1(clock()),
            UserExportWiring.useOutboundPort(ddbClient()),
            OrderExportWiring.outboundPort(ddbClient())
        );
      }
      return cachedApplicationService;
    }
  }

  private static RegisterPromotionServiceV1 service(){
    RegisterPromotionServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (RegisterPromotionWiring.class) {
      if (cachedService == null) {
        cachedService = new RegisterPromotionServiceImplV1(clock(), factory(), repository());
      }
      return cachedService;
    }
  }

  private static PromotionFactory factory(){
    PromotionFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (RegisterPromotionWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new PromotionFactory();
      }
      return cachedFactory;
    }
  }

  private static RegisterPromotionRepositoryV1 repository() {
    RegisterPromotionRepositoryV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (RegisterPromotionWiring.class) {
      if (cachedRepository == null) {
        cachedRepository = new RegisterPromotionRepositoryV1(ddbClient(), PROMOTION_TABLE, validator());
      }
      return cachedRepository;
    }
  }

  private static RegisterPromotionValidator validator(){
    RegisterPromotionValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (RegisterPromotionWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new RegisterPromotionValidator();
      }
      return cachedValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (RegisterPromotionWiring.class) {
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

    synchronized (RegisterPromotionWiring.class) {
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
}
