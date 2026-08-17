package com.memecommerce.memeemoji.wiring.export;

import com.memecommerce.memeemoji.infra.export.repository.MemeEmojiCommandOutboundDdbAdapterV1;
import com.memecommerce.memeemoji.infra.export.repository.MemeEmojiQueryOutboundDdbAdapterV1;
import com.memecommerce.memeemoji.infra.export.service.MemeEmojiCommandOutboundPortImplV1;
import com.memecommerce.memeemoji.infra.export.service.MemeEmojiQueryOutboundPortImplV1;
import com.memecommerce.memeemoji.infra.export.validator.MemeEmojiOutboundValidator;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiCommandOutboundPortV1;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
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
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile MemeEmojiQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile MemeEmojiCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile MemeEmojiQueryOutboundDdbAdapterV1 cachedDdbAdapter;
  private static volatile MemeEmojiCommandOutboundDdbAdapterV1 cachedCommandDdbAdapter;
  private static volatile MemeEmojiOutboundValidator cachedValidator;

  private static Clock clock() {
    return UTC_CLOCK;
  }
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

  public static MemeEmojiCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient){
    MemeEmojiCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;

    synchronized (MemeEmojiExportWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort
            = new MemeEmojiCommandOutboundPortImplV1(commandDdbAdapter(dynamoDbClient), clock());
      }
      return cachedCommandOutboundPort;
    }
  }

  public static MemeEmojiQueryOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return new MemeEmojiQueryOutboundPortImplV1(
        new MemeEmojiQueryOutboundDdbAdapterV1(dynamoDbClient, MEME_EMOJIS_TABLE, validator()));
  }

  private static MemeEmojiQueryOutboundDdbAdapterV1 adapter(){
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

  private static MemeEmojiCommandOutboundDdbAdapterV1 commandDdbAdapter(DynamoDbClient dynamoDbClient){
    MemeEmojiCommandOutboundDdbAdapterV1 local = cachedCommandDdbAdapter;
    if (local != null) return local;

    synchronized (MemeEmojiExportWiring.class) {
      if (cachedCommandDdbAdapter == null) {
        cachedCommandDdbAdapter = new MemeEmojiCommandOutboundDdbAdapterV1(
            dynamoDbClient, MEME_EMOJIS_TABLE, validator()
        );
      }
      return cachedCommandDdbAdapter;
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
    return AwsDdbClients.ddbClient();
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
