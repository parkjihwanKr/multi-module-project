package com.memecommerce.memeemoji.wiring.export;

import com.memecommerce.memeemoji.infra.export.repository.MemeEmojiCommandOutboundDdbAdapterV1;
import com.memecommerce.memeemoji.infra.export.repository.MemeEmojiQueryOutboundDdbAdapterV1;
import com.memecommerce.memeemoji.infra.export.service.MemeEmojiCommandOutboundPortImplV1;
import com.memecommerce.memeemoji.infra.export.service.MemeEmojiQueryOutboundPortImplV1;
import com.memecommerce.memeemoji.infra.export.validator.MemeEmojiOutboundValidator;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiCommandOutboundPortV1;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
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

public class MemeEmojiExportWiring {
  private MemeEmojiExportWiring(){}
  private static final String MEME_EMOJIS_TABLE =
      Optional.ofNullable(System.getenv("MEME_EMOJIS_TABLE"))
          .orElse("memeowhub-meme-emojis");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(MemeEmojiExportWiring.class);
  private static final LazyWiring<MemeEmojiQueryOutboundPortV1> cachedQueryOutboundPort =
      new LazyWiring<>(MemeEmojiExportWiring.class);
  private static final LazyWiring<MemeEmojiCommandOutboundPortV1> cachedCommandOutboundPort =
      new LazyWiring<>(MemeEmojiExportWiring.class);
  private static final LazyWiring<MemeEmojiQueryOutboundDdbAdapterV1> cachedDdbAdapter =
      new LazyWiring<>(MemeEmojiExportWiring.class);
  private static final LazyWiring<MemeEmojiCommandOutboundDdbAdapterV1> cachedCommandDdbAdapter =
      new LazyWiring<>(MemeEmojiExportWiring.class);
  private static final LazyWiring<MemeEmojiOutboundValidator> cachedValidator =
      new LazyWiring<>(MemeEmojiExportWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static MemeEmojiQueryOutboundPortV1 outboundPort() {
    return cachedQueryOutboundPort.get(() -> new MemeEmojiQueryOutboundPortImplV1(adapter()));
  }

  public static MemeEmojiCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient) {
    return cachedCommandOutboundPort.get(
        () -> new MemeEmojiCommandOutboundPortImplV1(commandDdbAdapter(dynamoDbClient), clock()));
  }

  public static MemeEmojiQueryOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return new MemeEmojiQueryOutboundPortImplV1(
        new MemeEmojiQueryOutboundDdbAdapterV1(dynamoDbClient, MEME_EMOJIS_TABLE, validator()));
  }

  private static MemeEmojiQueryOutboundDdbAdapterV1 adapter() {
    return cachedDdbAdapter.get(
        () -> new MemeEmojiQueryOutboundDdbAdapterV1(ddbClient(), MEME_EMOJIS_TABLE, validator()));
  }

  private static MemeEmojiCommandOutboundDdbAdapterV1 commandDdbAdapter(
      DynamoDbClient dynamoDbClient) {
    return cachedCommandDdbAdapter.get(
        () ->
            new MemeEmojiCommandOutboundDdbAdapterV1(
                dynamoDbClient,
                MEME_EMOJIS_TABLE,
                validator(),
                System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE")));
  }

  public static MemeEmojiOutboundValidator validator() {
    return cachedValidator.get(() -> new MemeEmojiOutboundValidator());
  }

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
}
