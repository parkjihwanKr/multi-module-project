package com.memecommerce.payment.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.payment.adapters.lambda.event.converter.PaymentOutboxConsumeConverter;
import com.memecommerce.payment.contract.app.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.contract.usecase.request.ConsumePaymentOutboxRequest;
import com.memecommerce.payment.wiring.event.PaymentEventWiring;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class PaymentOutboxConsumerHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final PaymentEventApplicationServiceV1 applicationService;
  private final software.amazon.awssdk.services.sqs.SqsClient retrySqs;
  private final String queueUrl;

  public PaymentOutboxConsumerHandler() {
    this(
        PaymentEventWiring.eventApplicationService(),
        com.memecommerce.platform.aws.sqs.SqsClients.sqs(),
        System.getenv("PAYMENT_OUTBOX_QUEUE_URL"));
  }

  public PaymentOutboxConsumerHandler(PaymentEventApplicationServiceV1 applicationService) {
    this(applicationService, null, null);
  }

  public PaymentOutboxConsumerHandler(
      PaymentEventApplicationServiceV1 applicationService,
      software.amazon.awssdk.services.sqs.SqsClient sqs,
      String queueUrl) {
    if (applicationService == null) {
      throw new IllegalArgumentException("paymentEventApplicationService is required");
    }
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
    this.retrySqs = sqs;
    this.queueUrl = queueUrl;
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    try (var budget =
        com.memecommerce.common.contract.retry.ExecutionBudget.start(
            java.time.Duration.ofMillis(
                context == null
                    ? 59000
                    : Math.max(0, context.getRemainingTimeInMillis() - 1000)))) {
      // 1) SQS 레코드가 없으면 정상 ACK 처리
      if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
        return new SQSBatchResponse(List.of());
      }

      List<BatchItemFailure> failures = new ArrayList<>();
      context.getLogger().log("PaymentOutboxConsumer: records=" + event.getRecords().size());

      // 2) 첫 실패 이후에는 나머지 항목도 재시도하여 후속 작업 진행을 중단한다.
      boolean stopped = false;
      for (SQSEvent.SQSMessage record : event.getRecords()) {
        if (record == null) continue;
        if (context.getRemainingTimeInMillis() > 0 && context.getRemainingTimeInMillis() < 15000)
          stopped = true;
        if (stopped) {
          failures.add(new BatchItemFailure(record.getMessageId()));
          continue;
        }

        try {
          // 3) SQS 메시지를 consume command로 변환
          ConsumePaymentOutboxRequest request = PaymentOutboxConsumeConverter.toRequest(record);

          // 4) Payment Outbox 후속 처리 흐름 위임
          applicationService.consume(request);
        } catch (com.memecommerce.common.contract.retry.RetryDeferredException deferred) {
          try {
            com.memecommerce.platform.aws.sqs.SqsRetryVisibility.defer(
                retrySqs,
                queueUrl,
                record.getReceiptHandle(),
                deferred.getNextRetryAt(),
                java.time.Clock.systemUTC());
          } catch (BusinessException exception) {
            context.getLogger().log("결제 재시도 가시성 변경에 실패했습니다.");
          } catch (RuntimeException exception) {
            context.getLogger().log("결제 재시도 가시성 변경에 실패했습니다.");
          }
          failures.add(new BatchItemFailure(record.getMessageId()));
          stopped = true;
        } catch (BusinessException exception) {
          addFailure(failures, record, context, "business-error", exception);
          stopped = true;
        } catch (IllegalArgumentException exception) {
          addFailure(failures, record, context, "invalid-message", exception);
          stopped = true;
        } catch (IllegalStateException exception) {
          addFailure(failures, record, context, "invalid-state", exception);
          stopped = true;
        } catch (RuntimeException exception) {
          addFailure(failures, record, context, "consume-failed", exception);
          stopped = true;
        }
      }

      return new SQSBatchResponse(failures);
    }
  }

  private void addFailure(
      List<BatchItemFailure> failures,
      SQSEvent.SQSMessage record,
      Context context,
      String reason,
      RuntimeException e) {
    failures.add(new BatchItemFailure(record.getMessageId()));
    context
        .getLogger()
        .log(
            "FAILED reason="
                + reason
                + " messageId="
                + record.getMessageId()
                + " err="
                + e.getMessage());
  }
}
