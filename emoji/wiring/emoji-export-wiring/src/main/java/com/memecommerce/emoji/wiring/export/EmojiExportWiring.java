package com.memecommerce.emoji.wiring.export;

import com.memecommerce.emoji.infra.export.repository.EmojiCommandOutboundDdbAdapterV1;
import com.memecommerce.emoji.infra.export.repository.EmojiQueryOutboundDdbAdapterV1;
import com.memecommerce.emoji.infra.export.service.EmojiCommandOutboundPortImplV1;
import com.memecommerce.emoji.infra.export.service.EmojiQueryOutboundPortImplV1;
import com.memecommerce.emoji.infra.export.validator.EmojiQueryOutboundValidator;
import com.memecommerce.emoji.infra.repository.EmojiTxnRepositoryImplV1;
import com.memecommerce.emoji.infra.service.EmojiTxnServiceImplV1;
import com.memecommerce.emoji.infra.validator.EmojiValidator;
import com.memecommerce.emoji.domain.factory.EmojiFactory;
import com.memecommerce.emoji.port.export.service.EmojiCommandOutboundPortV1;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class EmojiExportWiring {
  private EmojiExportWiring(){}
  private static final String EMOJIS_TABLE =
      Optional.ofNullable(System.getenv("EMOJIS_TABLE"))
          .orElse("memeowhub-emojis");
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE"))
          .orElse("memeowhub-catalog-outbox");
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile EmojiQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile EmojiCommandOutboundPortV1 cachedEmojiCommandOutboundPort;
  private static volatile EmojiQueryOutboundDdbAdapterV1 cachedDdbAdapter;
  private static volatile EmojiCommandOutboundDdbAdapterV1 cachedCommandOutboundDdbAdapter;
  private static volatile EmojiQueryOutboundValidator cachedValidator;
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  public static EmojiQueryOutboundPortV1 queryOutboundPort() {
    EmojiQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (EmojiExportWiring.class) {
      if (cachedQueryOutboundPort != null) return cachedQueryOutboundPort;

      cachedQueryOutboundPort = new EmojiQueryOutboundPortImplV1(ddbAdapter());
      return cachedQueryOutboundPort;
    }
  }

  public static EmojiCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient) {
    EmojiCommandOutboundPortV1 local = cachedEmojiCommandOutboundPort;
    if (local != null) return local;

    synchronized (EmojiExportWiring.class) {
      if (cachedEmojiCommandOutboundPort != null) return cachedEmojiCommandOutboundPort;

      cachedEmojiCommandOutboundPort
          = new EmojiCommandOutboundPortImplV1(
              commandDdbAdapter(dynamoDbClient),
              clock(),
              new EmojiTxnServiceImplV1(
                  clock(),
                  new EmojiFactory(),
                  new EmojiTxnRepositoryImplV1(
                      EMOJIS_TABLE,
                      COMMERCE_CATALOG_OUTBOX_TABLE,
                      dynamoDbClient,
                      new EmojiValidator())));
      return cachedEmojiCommandOutboundPort;
    }
  }

  private static Clock clock() {
    return UTC_CLOCK;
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

  private static EmojiCommandOutboundDdbAdapterV1 commandDdbAdapter(DynamoDbClient dynamoDbClient) {
    EmojiCommandOutboundDdbAdapterV1 local = cachedCommandOutboundDdbAdapter;
    if (local != null) return local;

    synchronized (EmojiExportWiring.class) {
      if (cachedCommandOutboundDdbAdapter != null) return cachedCommandOutboundDdbAdapter;

      cachedCommandOutboundDdbAdapter = new EmojiCommandOutboundDdbAdapterV1(
          dynamoDbClient, EMOJIS_TABLE, validator()
      );
      return cachedCommandOutboundDdbAdapter;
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
    return AwsDdbClients.ddbClient();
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
