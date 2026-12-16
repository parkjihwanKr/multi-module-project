package com.memecommerce.notification.adapters.lambda.payment.email;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.notification.port.email.service.PaymentNotificationApplicationServiceV1;
import com.memecommerce.notification.port.email.usecase.request.ConsumePaymentNotificationRequest;
import com.memecommerce.notification.wiring.email.NotificationEmailWiring;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.ArrayList;
import java.util.Objects;

public final class ConsumePaymentNotificationHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final PaymentNotificationApplicationServiceV1 applicationService;

  public ConsumePaymentNotificationHandler() {
    this(NotificationEmailWiring.paymentApplicationService());
  }

  public ConsumePaymentNotificationHandler(
      PaymentNotificationApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    var failures = new ArrayList<SQSBatchResponse.BatchItemFailure>();
    if (event == null || event.getRecords() == null)
      throw new IllegalArgumentException("SQS 이벤트가 필요합니다.");
    for (var record : event.getRecords()) {
      if (record == null || record.getMessageId() == null || record.getMessageId().isBlank())
        throw new IllegalArgumentException("SQS 메시지 ID가 필요합니다.");
      try {
        // 1) Pipes가 전달한 완료 이벤트의 확정된 스냅샷을 읽는다.
        var node = JsonMapperFactory.defaultMapper().readTree(record.getBody());
        applicationService.consume(
            ConsumePaymentNotificationRequest.of(
                node.path("sourceEventId").asText(null),
                node.path("eventType").asText(null),
                node.path("paymentId").asText(null),
                node.path("orderId").asText(null),
                node.path("sub").asText(null),
                node.path("amount").asText(null),
                node.path("currency").asText(null)));
      } catch (BusinessException exception) {
        failures.add(new SQSBatchResponse.BatchItemFailure(record.getMessageId()));
        if (context != null)
          context.getLogger().log("Payment notification rejected: " + exception.getErrorCode());
      } catch (Exception exception) {
        // 2) 실패 메시지만 재시도한다. 수신 주소와 결제 정보는 로그에 남기지 않는다.
        failures.add(new SQSBatchResponse.BatchItemFailure(record.getMessageId()));
        if (context != null)
          context
              .getLogger()
              .log("Payment notification failed: " + exception.getClass().getSimpleName());
      }
    }
    return new SQSBatchResponse(failures);
  }
}
