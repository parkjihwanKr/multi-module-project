package com.memecommerce.memeemoji.entitlement.wiring.export;

import com.memecommerce.memeemoji.entitlement.export.MemeEmojiEntitlementCommandOutboundPortV1;
import com.memecommerce.memeemoji.entitlement.infra.export.MemeEmojiEntitlementCommandCommandOutboundPortImplV1;
import com.memecommerce.memeemoji.entitlement.infra.repsitory.MemeEmojiEntitlementCommandDdbAdapterV1;
import com.memecommerce.memeemoji.entitlement.infra.validator.MemeEmojiEntitlementValidator;
import java.time.Clock;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class MemeEmojiEntitlementExportWiring {
  private MemeEmojiEntitlementExportWiring(){}
  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("MEME_EMOJI_ENTITLEMENT_TABLE"))
          .orElse("memeowhub-meme-emoji-entitlements");
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile MemeEmojiEntitlementValidator cachedValidator;
  private static volatile MemeEmojiEntitlementCommandDdbAdapterV1 cachedCommandDdbAdapter;
  private static volatile MemeEmojiEntitlementCommandOutboundPortV1 cachedCommandOutboundPort;

  public static MemeEmojiEntitlementCommandOutboundPortV1 commandOutboundPort() {
    MemeEmojiEntitlementCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementExportWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort =
            new MemeEmojiEntitlementCommandCommandOutboundPortImplV1(
                UTC_CLOCK,
                commandDdbAdapter());
      }
      return cachedCommandOutboundPort;
    }
  }

  private static MemeEmojiEntitlementCommandDdbAdapterV1 commandDdbAdapter() {
    MemeEmojiEntitlementCommandDdbAdapterV1 local = cachedCommandDdbAdapter;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementExportWiring.class) {
      if (cachedCommandDdbAdapter == null) {
        cachedCommandDdbAdapter =
            new MemeEmojiEntitlementCommandDdbAdapterV1(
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

    synchronized (MemeEmojiEntitlementExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new MemeEmojiEntitlementValidator();
      }
      return cachedValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementExportWiring.class) {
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

    synchronized (MemeEmojiEntitlementExportWiring.class) {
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
