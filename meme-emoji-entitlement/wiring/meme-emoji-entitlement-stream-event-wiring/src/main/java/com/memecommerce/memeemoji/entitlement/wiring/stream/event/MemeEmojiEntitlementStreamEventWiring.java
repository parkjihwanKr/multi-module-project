package com.memecommerce.memeemoji.entitlement.wiring.stream.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.memeemoji.enetitlement.infra.stream.event.service.MemeEmojiEntitlementOutboxStreamProcessorServiceImplV1;
import com.memecommerce.memeemoji.entitlement.port.stream.event.service.MemeEmojiEntitlementOutboxStreamProcessorServiceV1;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

public class MemeEmojiEntitlementStreamEventWiring {
  private MemeEmojiEntitlementStreamEventWiring(){}
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile SdkHttpClient cachedHttp;
  private static volatile SqsClient cachedSqs;
  private static volatile MemeEmojiEntitlementOutboxStreamProcessorServiceV1 cachedStreamProcessorService;

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;
    synchronized (MemeEmojiEntitlementStreamEventWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }

  private static Region region() {
    return Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));
  }

  private static SdkHttpClient httpClient() {
    SdkHttpClient local = cachedHttp;
    if (local != null) return local;
    synchronized (MemeEmojiEntitlementStreamEventWiring.class) {
      if (cachedHttp == null) {
        cachedHttp =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(300))
                .socketTimeout(Duration.ofSeconds(3))
                .build();
      }
      return cachedHttp;
    }
  }

  private static SqsClient sqs() {
    SqsClient local = cachedSqs;
    if (local != null) return local;
    synchronized (MemeEmojiEntitlementStreamEventWiring.class) {
      if (cachedSqs == null) {
        cachedSqs =
            SqsClient.builder()
                .region(region())
                .httpClient(httpClient())
                .overrideConfiguration(
                    ClientOverrideConfiguration.builder()
                        .apiCallAttemptTimeout(Duration.ofSeconds(2))
                        .apiCallTimeout(Duration.ofSeconds(8))
                        .retryPolicy(RetryPolicy.defaultRetryPolicy())
                        .build())
                .build();
      }
      return cachedSqs;
    }
  }

  public static MemeEmojiEntitlementOutboxStreamProcessorServiceV1 streamProcessorService(){
    MemeEmojiEntitlementOutboxStreamProcessorServiceV1 local = cachedStreamProcessorService;
    if (local != null) return local;
    synchronized (MemeEmojiEntitlementStreamEventWiring.class) {
      if (cachedStreamProcessorService == null)
        cachedStreamProcessorService
            = new MemeEmojiEntitlementOutboxStreamProcessorServiceImplV1(
            sqs(),
            System.getenv().getOrDefault(
                "EMOJI_ENTITLEMENT_OUTBOX_QUEUE_URL",
                "memeowhub-emoji-entitlement-outbox.fifo"),
            objectMapper());
      return cachedStreamProcessorService;
    }
  }
}
