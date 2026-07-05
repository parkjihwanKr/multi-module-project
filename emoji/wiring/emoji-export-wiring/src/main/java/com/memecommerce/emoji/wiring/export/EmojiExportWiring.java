package com.memecommerce.emoji.wiring.export;

import com.memecommerce.emoji.infra.export.repository.EmojiQueryOutboundDdbAdapterV1;
import com.memecommerce.emoji.infra.export.service.EmojiQueryOutboundPortImplV1;
import com.memecommerce.emoji.infra.export.validator.EmojiQueryOutboundValidator;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class EmojiExportWiring {
  private EmojiExportWiring(){}
  private static final String EMOJIS_TABLE =
      Optional.ofNullable(System.getenv("EMOJIS_TABLE"))
          .orElse("memeowhub-emojis");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile EmojiQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile EmojiQueryOutboundDdbAdapterV1 cachedDdbAdapter;
  private static volatile EmojiQueryOutboundValidator cachedValidator;
  public static EmojiQueryOutboundPortV1 queryOutboundPort() {
    EmojiQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (EmojiExportWiring.class) {
      if (cachedQueryOutboundPort != null) return cachedQueryOutboundPort;

      cachedQueryOutboundPort = new EmojiQueryOutboundPortImplV1(ddbAdapter());
      return cachedQueryOutboundPort;
    }
  }

  public static EmojiQueryOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient) {
    return new EmojiQueryOutboundPortImplV1(
        new EmojiQueryOutboundDdbAdapterV1(dynamoDbClient, EMOJIS_TABLE, validator()));
  }

  private static EmojiQueryOutboundDdbAdapterV1 ddbAdapter() {
    EmojiQueryOutboundDdbAdapterV1 local = cachedDdbAdapter;
    if (local != null) return local;

    synchronized (EmojiExportWiring.class) {
      if (cachedDdbAdapter != null) return cachedDdbAdapter;

      cachedDdbAdapter = new EmojiQueryOutboundDdbAdapterV1(
          ddbClient(), EMOJIS_TABLE, validator()
      );
      return cachedDdbAdapter;
    }
  }

  private static EmojiQueryOutboundValidator validator() {
    EmojiQueryOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (EmojiExportWiring.class) {
      if (cachedValidator != null) return cachedValidator;

      cachedValidator = new EmojiQueryOutboundValidator();
      return cachedValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (EmojiExportWiring.class) {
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

    synchronized (EmojiExportWiring.class) {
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
