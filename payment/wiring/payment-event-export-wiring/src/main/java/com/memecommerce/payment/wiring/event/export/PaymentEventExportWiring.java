package com.memecommerce.payment.wiring.event.export;

import com.memecommerce.payment.infra.event.export.repository.PaymentOutboundDdbAdapterV1;
import com.memecommerce.payment.infra.event.export.service.PaymentEventOutboundPortImplV1;
import com.memecommerce.payment.infra.event.export.validator.PaymentEventOutboundValidator;
import com.memecommerce.payment.port.event.export.service.PaymentEventOutboundPortV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PaymentEventExportWiring {
  private PaymentEventExportWiring(){}
  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("ENV_TABLE"))
          .orElseGet(() -> Optional.ofNullable(System.getenv("PAYMENT_TABLE_NAME"))
              .orElse("memeowhub-payments"));
  private static final String ENV_OUT_BOX =
      Optional.ofNullable(System.getenv("ENV_OUT_BOX"))
          .orElseGet(() -> Optional.ofNullable(System.getenv("PAYMENT_OUTBOX_TABLE_NAME"))
              .orElse("memeowhub-payments-outbox"));
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile PaymentEventOutboundPortV1 cachedEventOutboundPort;
  private static volatile PaymentOutboundDdbAdapterV1 cachedAdapter;
  private static volatile PaymentEventOutboundValidator cachedValidator;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static PaymentEventOutboundPortV1 eventOutboundPort() {
    PaymentEventOutboundPortV1 local = cachedEventOutboundPort;
    if (local != null) return local;

    synchronized (PaymentEventExportWiring.class) {
      if (cachedEventOutboundPort == null) {
        cachedEventOutboundPort =
            new PaymentEventOutboundPortImplV1(clock(), adapter());
      }
      return cachedEventOutboundPort;
    }
  }

  public static PaymentOutboundDdbAdapterV1 adapter() {
    PaymentOutboundDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (PaymentEventExportWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter = new PaymentOutboundDdbAdapterV1(
            ddbClient(), ENV_TABLE, ENV_OUT_BOX, validator()
        );
      }
      return cachedAdapter;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (PaymentEventExportWiring.class) {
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

    synchronized (PaymentEventExportWiring.class) {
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

  private static PaymentEventOutboundValidator validator() {
    PaymentEventOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (PaymentEventExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new PaymentEventOutboundValidator();
      }
      return cachedValidator;
    }
  }
}
