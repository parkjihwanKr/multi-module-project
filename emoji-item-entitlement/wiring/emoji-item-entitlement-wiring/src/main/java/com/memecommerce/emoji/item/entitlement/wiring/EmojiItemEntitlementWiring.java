package com.memecommerce.emoji.item.entitlement.wiring;

import com.memecommerce.emoji.item.entitlement.app.EmojiItemEntitlementApplicationServiceImplV1;
import com.memecommerce.emoji.item.entitlement.contract.app.EmojiItemEntitlementApplicationServiceV1;
import com.memecommerce.emoji.item.entitlement.infra.repository.EmojiItemEntitlementQueryRepositoryImplV1;
import com.memecommerce.emoji.item.entitlement.infra.service.EmojiItemEntitlementQueryServiceImplV1;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementQueryServiceV1;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class EmojiItemEntitlementWiring {
  private EmojiItemEntitlementWiring(){}
  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("EMOJI_ITEM_ENTITLEMENT_TABLE"))
          .orElse("memeowhub-emoji-item-entitlements");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile EmojiItemEntitlementQueryRepositoryImplV1 cachedQueryRepository;
  private static volatile EmojiItemEntitlementQueryServiceV1 cachedQueryService;
  private static volatile EmojiItemEntitlementApplicationServiceV1 cachedApplicationService;

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (EmojiItemEntitlementWiring.class) {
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

    synchronized (EmojiItemEntitlementWiring.class) {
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

  public static EmojiItemEntitlementQueryRepositoryImplV1 queryRepository() {
    EmojiItemEntitlementQueryRepositoryImplV1 local = cachedQueryRepository;
    if (local == null) {
      synchronized (EmojiItemEntitlementWiring.class) {
        local = cachedQueryRepository;
        if (local == null) {
          local = new EmojiItemEntitlementQueryRepositoryImplV1(ddbClient(), ENV_TABLE);
          cachedQueryRepository = local;
        }
      }
    }
    return local;
  }

  public static EmojiItemEntitlementQueryServiceV1 queryService() {
    EmojiItemEntitlementQueryServiceV1 local = cachedQueryService;
    if (local == null) {
      synchronized (EmojiItemEntitlementWiring.class) {
        local = cachedQueryService;
        if (local == null) {
          local = new EmojiItemEntitlementQueryServiceImplV1(queryRepository());
          cachedQueryService = local;
        }
      }
    }
    return local;
  }

  public static EmojiItemEntitlementApplicationServiceV1 applicationService() {
    EmojiItemEntitlementApplicationServiceV1 local = cachedApplicationService;
    if (local == null) {
      synchronized (EmojiItemEntitlementWiring.class) {
        local = cachedApplicationService;
        if (local == null) {
          local = new EmojiItemEntitlementApplicationServiceImplV1(queryService());
          cachedApplicationService = local;
        }
      }
    }
    return local;
  }
}
