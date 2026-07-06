package com.memecommerce.promotion.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.promotion.infra.export.repository.PromotionOutboundDdbAdapterV1;
import com.memecommerce.promotion.infra.export.repository.PromotionOutboxOutboundDdbAdapterV1;
import com.memecommerce.promotion.infra.export.service.PromotionOutboxOutboundPortImplV1;
import com.memecommerce.promotion.infra.export.service.PromotionQueryOutboundPortImplV1;
import com.memecommerce.promotion.port.export.service.PromotionOutboxOutboundPortV1;
import com.memecommerce.promotion.port.export.service.PromotionQueryOutboundPortV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PromotionExportWiring {
  private PromotionExportWiring(){}
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE"))
          .orElse("memeowhub-promotions");
  private static final String PROMOTION_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_OUTBOX_TABLE"))
          .orElse("memeowhub-promotions-outbox");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile PromotionQueryOutboundPortV1 cachedOutboundPort;
  private static volatile PromotionOutboundDdbAdapterV1 cachedAdapter;
  private static volatile PromotionOutboxOutboundPortV1 cachedOutboxOutboundPort;
  private static volatile PromotionOutboxOutboundDdbAdapterV1 cachedOutboxAdapter;

  private static Clock clock() {
    return UTC_CLOCK;
  }
  public static PromotionQueryOutboundPortV1 outboundPort(){
    PromotionQueryOutboundPortV1 local = cachedOutboundPort;
    if (local != null) return local;

    synchronized (PromotionExportWiring.class) {
      if (cachedOutboundPort == null) {
        cachedOutboundPort = new PromotionQueryOutboundPortImplV1(adapter(ddbClient()));
      }
      return cachedOutboundPort;
    }
  }

  public static PromotionQueryOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient){
    return new PromotionQueryOutboundPortImplV1(adapter(dynamoDbClient));
  }

  public static PromotionOutboxOutboundPortV1 outboxOutboundPort(){
    PromotionOutboxOutboundPortV1 local = cachedOutboxOutboundPort;
    if (local != null) return local;

    synchronized (PromotionExportWiring.class) {
      if (cachedOutboxOutboundPort == null) {
        cachedOutboxOutboundPort = new PromotionOutboxOutboundPortImplV1(
            clock(), outboxAdapter(ddbClient()));
      }
      return cachedOutboxOutboundPort;
    }
  }

  public static PromotionOutboxOutboundPortV1 outboxOutboundPort(DynamoDbClient dynamoDbClient){
    return new PromotionOutboxOutboundPortImplV1(
            clock(), outboxAdapter(dynamoDbClient));
  }

  private static PromotionOutboundDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient){
    PromotionOutboundDdbAdapterV1 local = cachedAdapter;
    if (local != null) return cachedAdapter;

    synchronized (PromotionExportWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter = new PromotionOutboundDdbAdapterV1(dynamoDbClient, PROMOTION_TABLE);
      }
      return cachedAdapter;
    }
  }

  private static PromotionOutboxOutboundDdbAdapterV1 outboxAdapter(DynamoDbClient dynamoDbClient) {
    PromotionOutboxOutboundDdbAdapterV1 local = cachedOutboxAdapter;
    if (local != null) return cachedOutboxAdapter;

    synchronized (PromotionExportWiring.class) {
      if (cachedOutboxAdapter == null) {
        cachedOutboxAdapter = new PromotionOutboxOutboundDdbAdapterV1(
            dynamoDbClient, PROMOTION_TABLE, PROMOTION_OUTBOX_TABLE);
      }
      return cachedOutboxAdapter;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  // 경량 Lambda 사용을 위해 사용, 공식 AWS 문서 참조
  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (PromotionExportWiring.class) {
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
        .retryStrategy(
            StandardRetryStrategy.builder()
                .maxAttempts(2)
                .build())
        .build();
  }
}
