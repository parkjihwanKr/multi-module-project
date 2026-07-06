package com.memecommerce.memeemoji.entitlment.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.memeemoji.entitlement.infra.repsitory.MemeEmojiEntitlementAtomicRepositoryV1;
import com.memecommerce.memeemoji.entitlement.infra.service.MemeEmojiEntitlementCommandServiceImplV1;
import com.memecommerce.memeemoji.entitlement.infra.validator.MemeEmojiEntitlementValidator;
import com.memecommerce.memeemoji.entitlement.service.MemeEmojiEntitlementCommandServiceV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class MemeEmojiEntitlementWiring {
  private MemeEmojiEntitlementWiring(){}
  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("MEME_EMOJI_ENTITLEMENT_TABLE"))
          .orElse("memeowhub-meme-emoji-entitlements");
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile MemeEmojiEntitlementValidator cachedValidator;
  private static volatile MemeEmojiEntitlementAtomicRepositoryV1 cachedCommandDdbAdapter;
  private static volatile MemeEmojiEntitlementCommandServiceV1 cachedCommandOutboundPort;

  public static MemeEmojiEntitlementCommandServiceV1 commandOutboundPort() {
    MemeEmojiEntitlementCommandServiceV1 local = cachedCommandOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort =
            new MemeEmojiEntitlementCommandServiceImplV1(
                UTC_CLOCK,
                commandDdbAdapter());
      }
      return cachedCommandOutboundPort;
    }
  }

  private static MemeEmojiEntitlementAtomicRepositoryV1 commandDdbAdapter() {
    MemeEmojiEntitlementAtomicRepositoryV1 local = cachedCommandDdbAdapter;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementWiring.class) {
      if (cachedCommandDdbAdapter == null) {
        cachedCommandDdbAdapter =
            new MemeEmojiEntitlementAtomicRepositoryV1(
                ddbClient(),
                ENV_TABLE,
                validator());
      }
      return cachedCommandDdbAdapter;
    }
  }

  private static MemeEmojiEntitlementValidator validator() {
    MemeEmojiEntitlementValidator local = cachedValidator;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new MemeEmojiEntitlementValidator();
      }
      return cachedValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementWiring.class) {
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
