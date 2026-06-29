package com.memecommerce.payment.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.payment.adapters.lambda.event.converter.PaymentOutboxConsumeConverter;
import com.memecommerce.payment.contract.app.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.contract.usecase.request.ConsumePaymentOutboxRequest;
import com.memecommerce.payment.wiring.event.PaymentEventWiring;
import java.util.ArrayList;
import java.util.List;

public class PaymentOutboxConsumerHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final PaymentEventApplicationServiceV1 paymentEventApplicationService;

  public PaymentOutboxConsumerHandler() {
    this(PaymentEventWiring.eventApplicationService());
  }

  public PaymentOutboxConsumerHandler(
      PaymentEventApplicationServiceV1 paymentEventApplicationService) {
    if (paymentEventApplicationService == null) {
      throw new IllegalArgumentException("paymentEventApplicationService is required");
    }
    this.paymentEventApplicationService = paymentEventApplicationService;
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    // 1) SQS 레코드가 없으면 정상 ACK 처리
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return new SQSBatchResponse(List.of());
    }

    List<BatchItemFailure> failures = new ArrayList<>();
    context.getLogger().log("PaymentOutboxConsumer: records=" + event.getRecords().size());

    // 2) 각 레코드를 처리하고 실패한 항목만 부분 실패로 반환
    for (SQSEvent.SQSMessage record : event.getRecords()) {
      if (record == null) continue;

      try {
        // 3) SQS 메시지를 consume command로 변환
        ConsumePaymentOutboxRequest request = PaymentOutboxConsumeConverter.toRequest(record);

        // 4) Payment Outbox 후속 처리 흐름 위임
        paymentEventApplicationService.consume(request);
      } catch (IllegalArgumentException e) {
        addFailure(failures, record, context, "invalid-message", e);
      } catch (IllegalStateException e) {
        addFailure(failures, record, context, "invalid-state", e);
      } catch (RuntimeException e) {
        addFailure(failures, record, context, "consume-failed", e);
      }
    }

    return new SQSBatchResponse(failures);
  }

  private void addFailure(
      List<BatchItemFailure> failures,
      SQSEvent.SQSMessage record,
      Context context,
      String reason,
      RuntimeException e) {
    failures.add(new BatchItemFailure(record.getMessageId()));
    context.getLogger().log(
        "FAILED reason=" + reason + " messageId=" + record.getMessageId()
            + " err=" + e.getMessage());
  }
}