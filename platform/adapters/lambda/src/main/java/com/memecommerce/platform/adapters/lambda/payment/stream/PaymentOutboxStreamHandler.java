package com.memecommerce.platform.adapters.lambda.payment.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.usecase.outbox.PublishPaymentOutboxToQueueCommand;
import com.memecommerce.platform.adapters.lambda.payment.converter.PaymentOutboxStreamCommandConverter;
import com.memecommerce.platform.wiring.PlatformWiring;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PaymentOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private static final PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService
      = PlatformWiring.paymentOutboxProcessorService();

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishPaymentOutboxToQueueCommand cmd
          = PaymentOutboxStreamCommandConverter.toCommand(event);

      // 빈 이벤트면 그냥 종료
      if (cmd == null || cmd.getOutboxIds().isEmpty()) return null;

      paymentOutboxProcessorService.publishToQueue(cmd);
      return null;

    } catch (Exception e) {
      log.error("PaymentOutboxStreamHandler failed", e);
      throw e;
    }
  }
}
