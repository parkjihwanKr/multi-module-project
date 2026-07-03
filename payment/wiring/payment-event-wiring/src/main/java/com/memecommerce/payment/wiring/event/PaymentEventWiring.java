package com.memecommerce.payment.wiring.event;

import com.memecommerce.emoji.entitlment.wiring.event.export.EmojiEntitlementEventExportWiring;
import com.memecommerce.memeemoji.entitlement.wiring.event.export.MemeEmojiEntitlementEventExportWiring;
import com.memecommerce.payment.app.event.PaymentOutboxConsumeApplicationServiceImplV1;
import com.memecommerce.payment.contract.app.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.wiring.PaymentWiring;
import com.memecommerce.payment.wiring.export.PaymentExportWiring;
import java.time.Clock;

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
        cachedPaymentEventApplicationService =
            new PaymentOutboxConsumeApplicationServiceImplV1(
                PaymentWiring.paymentCommandService(),
                PaymentWiring.paymentOutboxProcessorService(),
                PaymentExportWiring.paymentOutboundPort(),
                PaymentWiring.paymentProviderGatewayService(),
                EmojiEntitlementEventExportWiring.eventOutboundPort(),
                MemeEmojiEntitlementEventExportWiring.eventOutboundPort(),
                clock());
      }
      return cachedPaymentEventApplicationService;
    }
  }
}
