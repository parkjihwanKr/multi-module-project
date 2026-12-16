package com.memecommerce.payment.wiring.burst.confirm;

import com.memecommerce.payment.contract.app.ConfirmOrderPaymentApplicationServiceV1;
import com.memecommerce.payment.wiring.PaymentWiring;

public final class BurstConfirmPaymentWiring {
  private BurstConfirmPaymentWiring() {}

  public static ConfirmOrderPaymentApplicationServiceV1 applicationService() {
    return PaymentWiring.orderConfirmApplicationService();
  }
}
