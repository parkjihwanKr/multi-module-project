package com.memecommerce.payment.wiring.event;

import com.memecommerce.emoji.item.entitlement.wiring.consumer.event.EmojiItemEntitlementExportWiring;
import com.memecommerce.emoji.wiring.export.EmojiExportWiring;
import com.memecommerce.memeemoji.wiring.export.MemeEmojiExportWiring;
import com.memecommerce.payment.app.event.PaymentOutboxConsumeApplicationServiceImplV1;
import com.memecommerce.payment.contract.app.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.wiring.PaymentWiring;
import com.memecommerce.payment.wiring.export.PaymentExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import java.time.Clock;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PaymentEventWiring {
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile PaymentEventApplicationServiceV1 cachedPaymentEventApplicationService;
  private PaymentEventWiring() {}

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static PaymentEventApplicationServiceV1 eventApplicationService() {
    PaymentEventApplicationServiceV1 local = cachedPaymentEventApplicationService;
    if (local != null) return local;

    synchronized (PaymentEventWiring.class) {
      if (cachedPaymentEventApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedPaymentEventApplicationService =
            new PaymentOutboxConsumeApplicationServiceImplV1(
                PaymentWiring.paymentCommandService(dynamoDbClient),
                PaymentWiring.paymentOutboxProcessorService(dynamoDbClient),
                PaymentExportWiring.paymentOutboundPort(dynamoDbClient),
                PaymentWiring.paymentProviderGatewayService(),
                EmojiItemEntitlementExportWiring.outboundPort(dynamoDbClient),
                EmojiExportWiring.queryOutboundPort(dynamoDbClient),
                MemeEmojiExportWiring.outboundPort(dynamoDbClient),
                clock());
      }
      return cachedPaymentEventApplicationService;
    }
  }
  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
