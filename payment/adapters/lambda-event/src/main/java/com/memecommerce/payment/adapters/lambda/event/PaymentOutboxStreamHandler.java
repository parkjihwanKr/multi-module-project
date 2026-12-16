package com.memecommerce.payment.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.payment.adapters.lambda.event.converter.PaymentOutboxStreamRequestConverter;
import com.memecommerce.payment.contract.app.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.contract.usecase.request.PublishPaymentOutboxToQueueRequest;
import com.memecommerce.payment.wiring.event.PaymentEventWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PaymentOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final PaymentEventApplicationServiceV1 applicationService;

  public PaymentOutboxStreamHandler() {
    this(PaymentEventWiring.eventApplicationService());
  }

  public PaymentOutboxStreamHandler(PaymentEventApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      // 1) DynamoDB Stream 레코드를 publish command로 변환
      PublishPaymentOutboxToQueueRequest request =
          PaymentOutboxStreamRequestConverter.toRequest(event);

      // 2) 발행 대상이 없으면 정상 ACK 처리
      if (request.getOutboxIds().isEmpty()) return null;

      // 3) Queue 발행 흐름 위임
      applicationService.publishToQueue(request);
      return null;
    } catch (BusinessException exception) {
      log.error("PaymentOutboxStreamHandler business failure", exception);
      throw exception;
    } catch (IllegalArgumentException exception) {
      log.error("PaymentOutboxStreamHandler invalid event", exception);
      throw exception;
    } catch (IllegalStateException exception) {
      log.error("PaymentOutboxStreamHandler invalid state", exception);
      throw exception;
    } catch (RuntimeException exception) {
      log.error("PaymentOutboxStreamHandler failed", exception);
      throw exception;
    }
  }
}
