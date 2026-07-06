package com.memecommerce.payment.wiring.event;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.emoji.entitlement.wiring.export.EmojiEntitlementExportWiring;
import com.memecommerce.memeemoji.entitlement.wiring.export.MemeEmojiEntitlementExportWiring;
import com.memecommerce.payment.app.event.PaymentOutboxConsumeApplicationServiceImplV1;
import com.memecommerce.payment.contract.app.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.wiring.PaymentWiring;
import com.memecommerce.payment.wiring.export.PaymentExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PaymentEventWiring {
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile PaymentEventApplicationServiceV1 cachedPaymentEventApplicationService;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private PaymentEventWiring() {}

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static PaymentEventApplicationServiceV1 eventApplicationService() {
    PaymentEventApplicationServiceV1 local = cachedPaymentEventApplicationService;
    if (local != null) return local;

    synchronized (PaymentEventWiring.class) {
      if (cachedPaymentEventApplicationService == null) {
        cachedPaymentEventApplicationService =
            new PaymentOutboxConsumeApplicationServiceImplV1(
                PaymentWiring.paymentCommandService(ddbClient()),
                PaymentWiring.paymentOutboxProcessorService(ddbClient()),
                PaymentExportWiring.paymentOutboundPort(ddbClient()),
                PaymentWiring.paymentProviderGatewayService(),
                EmojiEntitlementExportWiring.commandOutboundPort(ddbClient()),
                MemeEmojiEntitlementExportWiring.outboundPort(ddbClient()),
                clock());
      }
      return cachedPaymentEventApplicationService;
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

    synchronized (PaymentEventWiring.class) {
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
