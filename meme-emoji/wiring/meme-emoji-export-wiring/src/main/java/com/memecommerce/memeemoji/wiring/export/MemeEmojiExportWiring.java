package com.memecommerce.memeemoji.wiring.export;

import com.memecommerce.memeemoji.infra.export.repository.MemeEmojiQueryOutboundDdbAdapterV1;
import com.memecommerce.memeemoji.infra.export.service.MemeEmojiQueryOutboundPortImplV1;
import com.memecommerce.memeemoji.infra.export.validator.MemeEmojiOutboundValidator;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class MemeEmojiExportWiring {
  private MemeEmojiExportWiring(){}
  private static final String MEME_EMOJIS_TABLE =
      Optional.ofNullable(System.getenv("MEME_EMOJIS_TABLE"))
          .orElse("memeowhub-meme-emojis");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static MemeEmojiQueryOutboundPortV1 cachedQueryOutboundPort;
  private static MemeEmojiQueryOutboundDdbAdapterV1 cachedDdbAdapter;
  private static MemeEmojiOutboundValidator cachedValidator;
  
  public static MemeEmojiQueryOutboundPortV1 outboundPort(){
    MemeEmojiQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (MemeEmojiExportWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new MemeEmojiQueryOutboundPortImplV1(adapter());
      }
      return cachedQueryOutboundPort;
    }
  }

  public static MemeEmojiQueryOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return new MemeEmojiQueryOutboundPortImplV1(
        new MemeEmojiQueryOutboundDdbAdapterV1(dynamoDbClient, MEME_EMOJIS_TABLE, validator()));
  }

  public static MemeEmojiQueryOutboundDdbAdapterV1 adapter(){
    MemeEmojiQueryOutboundDdbAdapterV1 local = cachedDdbAdapter;
    if (local != null) return local;

    synchronized (MemeEmojiExportWiring.class) {
      if (cachedDdbAdapter == null) {
        cachedDdbAdapter = new MemeEmojiQueryOutboundDdbAdapterV1(
            ddbClient(), MEME_EMOJIS_TABLE, validator()
        );
      }
      return cachedDdbAdapter;
    }
  }

  public static MemeEmojiOutboundValidator validator(){
    MemeEmojiOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (MemeEmojiExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new MemeEmojiOutboundValidator();
      }
      return cachedValidator;
    }
  }
  
  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiExportWiring.class) {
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

    synchronized (MemeEmojiExportWiring.class) {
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
