package com.memecommerce.payment.wiring.export;

import com.memecommerce.payment.infra.export.repository.PaymentDdbAdapterV1;
import com.memecommerce.payment.infra.export.service.PaymentOutboundPortImplV1;
import com.memecommerce.payment.infra.export.validator.PaymentOutboundValidator;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PaymentExportWiring {
  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("ENV_TABLE"))
          .orElseGet(
              () ->
                  Optional.ofNullable(System.getenv("PAYMENT_TABLE_NAME"))
                      .orElse("memeowhub-payments"));
  private static final String ENV_OUT_BOX =
      Optional.ofNullable(System.getenv("ENV_OUT_BOX"))
          .orElseGet(
              () ->
                  Optional.ofNullable(System.getenv("PAYMENT_OUTBOX_TABLE_NAME"))
                      .orElse("memeowhub-payments-outbox"));
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile PaymentOutboundPortV1 cachedPaymentOutboundPort;
  private static volatile PaymentDdbAdapterV1 cachedAdapter;
  private static volatile PaymentOutboundValidator cachedValidator;

  private PaymentExportWiring() {}

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) return local;

    synchronized (PaymentExportWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(
                    Region.of(
                        Optional.ofNullable(System.getenv("AWS_REGION"))
                            .orElse("ap-northeast-2")))
                .httpClient(ddbHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) return local;

    synchronized (PaymentExportWiring.class) {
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
        .retryStrategy(StandardRetryStrategy.builder().maxAttempts(2).build())
        .build();
  }

  public static PaymentOutboundPortV1 paymentOutboundPort(DynamoDbClient dynamoDbClient) {
    return new PaymentOutboundPortImplV1(
        clock(),
        new PaymentDdbAdapterV1(dynamoDbClient, ENV_TABLE, ENV_OUT_BOX, validator()));
  }

  public static PaymentOutboundPortV1 paymentOutboundPort() {
    PaymentOutboundPortV1 local = cachedPaymentOutboundPort;
    if (local != null) return local;

    synchronized (PaymentExportWiring.class) {
      if (cachedPaymentOutboundPort == null) {
        cachedPaymentOutboundPort = new PaymentOutboundPortImplV1(clock(), adapter());
      }
      return cachedPaymentOutboundPort;
    }
  }

  public static PaymentDdbAdapterV1 adapter() {
    PaymentDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (PaymentExportWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter = new PaymentDdbAdapterV1(ddbClient(), ENV_TABLE, ENV_OUT_BOX, validator());
      }
      return cachedAdapter;
    }
  }

  public static PaymentOutboundValidator validator() {
    PaymentOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (PaymentExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new PaymentOutboundValidator();
      }
      return cachedValidator;
    }
  }
}
