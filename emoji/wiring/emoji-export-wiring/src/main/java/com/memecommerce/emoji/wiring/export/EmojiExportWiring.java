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
import com.memecommerce.platform.wiring.LazyWiring;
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
  private static final LazyWiring<EmojiQueryOutboundPortV1> cachedQueryOutboundPort =
      new LazyWiring<>(EmojiExportWiring.class);
  private static final LazyWiring<EmojiCommandOutboundPortV1> cachedEmojiCommandOutboundPort =
      new LazyWiring<>(EmojiExportWiring.class);
  private static final LazyWiring<EmojiQueryOutboundDdbAdapterV1> cachedDdbAdapter =
      new LazyWiring<>(EmojiExportWiring.class);
  private static final LazyWiring<EmojiCommandOutboundDdbAdapterV1>
      cachedCommandOutboundDdbAdapter = new LazyWiring<>(EmojiExportWiring.class);
  private static final LazyWiring<EmojiQueryOutboundValidator> cachedValidator =
      new LazyWiring<>(EmojiExportWiring.class);
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  public static EmojiQueryOutboundPortV1 queryOutboundPort() {
    return cachedQueryOutboundPort.get(() -> new EmojiQueryOutboundPortImplV1(ddbAdapter()));
  }

  public static EmojiCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient) {
    return cachedEmojiCommandOutboundPort.get(
        () ->
            new EmojiCommandOutboundPortImplV1(
                commandDdbAdapter(dynamoDbClient),
                clock(),
                new EmojiTxnServiceImplV1(
                    clock(),
                    new EmojiFactory(),
                    new EmojiTxnRepositoryImplV1(
                        EMOJIS_TABLE,
                        COMMERCE_CATALOG_OUTBOX_TABLE,
                        dynamoDbClient,
                        new EmojiValidator()))));
  }

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static EmojiQueryOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient) {
    return new EmojiQueryOutboundPortImplV1(
        new EmojiQueryOutboundDdbAdapterV1(dynamoDbClient, EMOJIS_TABLE, validator()));
  }

  private static EmojiQueryOutboundDdbAdapterV1 ddbAdapter() {
    return cachedDdbAdapter.get(
        () -> new EmojiQueryOutboundDdbAdapterV1(ddbClient(), EMOJIS_TABLE, validator()));
  }

  private static EmojiCommandOutboundDdbAdapterV1 commandDdbAdapter(DynamoDbClient dynamoDbClient) {
    return cachedCommandOutboundDdbAdapter.get(
        () -> new EmojiCommandOutboundDdbAdapterV1(dynamoDbClient, EMOJIS_TABLE, validator()));
  }

  private static EmojiQueryOutboundValidator validator() {
    return cachedValidator.get(() -> new EmojiQueryOutboundValidator());
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
