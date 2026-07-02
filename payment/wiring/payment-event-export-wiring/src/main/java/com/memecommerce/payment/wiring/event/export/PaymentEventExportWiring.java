package com.memecommerce.payment.wiring.event.export;

import com.memecommerce.payment.infra.event.export.service.PaymentEventOutboundPortImplV1;
import com.memecommerce.payment.port.event.export.service.PaymentEventOutboundPortV1;
import com.memecommerce.payment.wiring.export.PaymentExportWiring;

public class PaymentEventExportWiring {
  private PaymentEventExportWiring(){}

  private static volatile PaymentEventOutboundPortV1 cachedEventOutboundPort;
  public static PaymentEventOutboundPortV1 eventOutboundPort() {
    PaymentEventOutboundPortV1 local = cachedEventOutboundPort;
    if (local != null) return local;

    synchronized (PaymentEventExportWiring.class) {
      if (cachedEventOutboundPort == null) {
        cachedEventOutboundPort =
            new PaymentEventOutboundPortImplV1(PaymentExportWiring.paymentOutboundPort());
      }
      return cachedEventOutboundPort;
    }
  }
}
