package com.memecommerce.platform.adapters.lambda.payment;

import com.memecommerce.payment.infra.factory.PaymentServiceFactory;
import com.memecommerce.payment.infra.toss.factory.TossPaymentServiceFactory;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;

public class PaymentPorts {
  private static final PaymentCommandServiceV1 PAYMENT_COMMAND_SERVICE = create();

  private PaymentPorts(){}
  private static PaymentCommandServiceV1 create(){
    return PaymentServiceFactory.fromEnv(null);
  }

  private static PaymentCommandServiceV1 createToss(){
    return TossPaymentServiceFactory.fromEnv();
  }
  public static PaymentCommandServiceV1 paymentCommandService() {
    return PAYMENT_COMMAND_SERVICE;
  }
}
