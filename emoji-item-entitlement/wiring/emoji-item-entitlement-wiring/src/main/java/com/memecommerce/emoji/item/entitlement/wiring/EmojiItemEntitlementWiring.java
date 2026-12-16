package com.memecommerce.emoji.item.entitlement.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.emoji.item.entitlement.app.EmojiItemEntitlementApplicationServiceImplV1;
import com.memecommerce.emoji.item.entitlement.contract.app.EmojiItemEntitlementApplicationServiceV1;
import com.memecommerce.emoji.item.entitlement.infra.repository.EmojiItemEntitlementQueryRepositoryImplV1;
import com.memecommerce.emoji.item.entitlement.infra.service.EmojiItemEntitlementQueryServiceImplV1;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementQueryServiceV1;
import com.memecommerce.emoji.wiring.export.EmojiExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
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
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(EmojiItemEntitlementWiring.class);
  private static final LazyWiring<EmojiItemEntitlementQueryRepositoryImplV1> cachedQueryRepository =
      new LazyWiring<>(EmojiItemEntitlementWiring.class);
  private static final LazyWiring<EmojiItemEntitlementQueryServiceV1> cachedQueryService =
      new LazyWiring<>(EmojiItemEntitlementWiring.class);
  private static final LazyWiring<EmojiItemEntitlementApplicationServiceV1>
      cachedApplicationService = new LazyWiring<>(EmojiItemEntitlementWiring.class);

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

  public static EmojiItemEntitlementQueryRepositoryImplV1 queryRepository() {
    return cachedQueryRepository.get(
        () -> new EmojiItemEntitlementQueryRepositoryImplV1(ddbClient(), ENV_TABLE));
  }

  public static EmojiItemEntitlementQueryServiceV1 queryService() {
    return cachedQueryService.get(
        () -> new EmojiItemEntitlementQueryServiceImplV1(queryRepository()));
  }

  public static EmojiItemEntitlementApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () ->
            new EmojiItemEntitlementApplicationServiceImplV1(
                queryService(), EmojiExportWiring.queryOutboundPort()));
  }
}
