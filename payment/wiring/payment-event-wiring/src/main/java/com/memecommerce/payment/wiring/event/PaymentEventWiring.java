package com.memecommerce.payment.wiring.event;

import com.memecommerce.cart.wiring.export.CartExportWiring;
import com.memecommerce.emoji.item.entitlement.wiring.consumer.event.EmojiItemEntitlementExportWiring;
import com.memecommerce.emoji.wiring.export.EmojiExportWiring;
import com.memecommerce.memeemoji.wiring.export.MemeEmojiExportWiring;
import com.memecommerce.order.wiring.export.OrderExportWiring;
import com.memecommerce.payment.app.event.PaymentEventApplicationServiceImplV1;
import com.memecommerce.payment.contract.app.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.wiring.PaymentWiring;
import com.memecommerce.payment.wiring.export.PaymentExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.promotion.wiring.export.PromotionExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PaymentEventWiring {
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<PaymentEventApplicationServiceV1>
      cachedPaymentEventApplicationService = new LazyWiring<>(PaymentEventWiring.class);

  private PaymentEventWiring() {}

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static PaymentEventApplicationServiceV1 eventApplicationService() {
    return cachedPaymentEventApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new PaymentEventApplicationServiceImplV1(
              PaymentWiring.paymentCommandService(dynamoDbClient),
              PaymentWiring.paymentOutboxProcessorService(dynamoDbClient),
              PaymentExportWiring.paymentOutboundPort(dynamoDbClient),
              PaymentWiring.paymentProviderGatewayService(),
              EmojiItemEntitlementExportWiring.outboundPort(dynamoDbClient),
              EmojiExportWiring.queryOutboundPort(dynamoDbClient),
              MemeEmojiExportWiring.outboundPort(dynamoDbClient),
              MemeEmojiExportWiring.commandOutboundPort(dynamoDbClient),
              OrderExportWiring.outboundPort(dynamoDbClient),
              PromotionExportWiring.commandOutboundPort(dynamoDbClient),
              CartExportWiring.queryOutboundPort(dynamoDbClient),
              clock());
        });
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
