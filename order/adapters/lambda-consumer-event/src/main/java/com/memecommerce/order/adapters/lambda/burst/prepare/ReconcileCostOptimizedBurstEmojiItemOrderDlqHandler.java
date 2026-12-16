package com.memecommerce.order.adapters.lambda.burst.prepare;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.contract.retry.ExecutionBudget;
import com.memecommerce.order.contract.app.CostOptimizedBurstEmojiItemOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.ConsumeEmojiItemOrderRequest;
import com.memecommerce.order.wiring.burst.prepare.CostOptimizedBurstPrepareEmojiItemOrderWiring;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Objects;
import java.util.function.BiConsumer;
import lombok.extern.slf4j.Slf4j;

/** DLQ에서 주문 커밋 여부를 대조한다. 보정 실패 메시지는 삭제하지 않는다. */
@Slf4j
public final class ReconcileCostOptimizedBurstEmojiItemOrderDlqHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final CostOptimizedBurstEmojiItemOrderApplicationServiceV1 application;
  private final BiConsumer<String, Boolean> notification;

  public ReconcileCostOptimizedBurstEmojiItemOrderDlqHandler() {
    this(CostOptimizedBurstPrepareEmojiItemOrderWiring.applicationService(), DlqSlackNotifier.fromEnvironment());
  }

  public ReconcileCostOptimizedBurstEmojiItemOrderDlqHandler(
      CostOptimizedBurstEmojiItemOrderApplicationServiceV1 application) {
    this(application, (messageId, reconciled) -> {});
  }

  ReconcileCostOptimizedBurstEmojiItemOrderDlqHandler(
      CostOptimizedBurstEmojiItemOrderApplicationServiceV1 application,
      BiConsumer<String, Boolean> notification) {
    this.application = Objects.requireNonNull(application);
    this.notification = Objects.requireNonNull(notification);
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    var failures = new ArrayList<SQSBatchResponse.BatchItemFailure>();
    boolean stopped = false;
    try (var budget = ExecutionBudget.start(Duration.ofMillis(
        context == null ? 29000 : Math.max(0, context.getRemainingTimeInMillis() - 1000)))) {
      for (var message : event.getRecords()) {
        if (stopped) {
          failures.add(new SQSBatchResponse.BatchItemFailure(message.getMessageId()));
          continue;
        }
        boolean reconciled = false;
        try {
          application.reconcileDeadLetter(ConsumeEmojiItemOrderRequest.of(message.getBody(), 1));
          reconciled = true;
          log.info("event=cost_order_dlq_reconciled messageId={}", message.getMessageId());
        } catch (RuntimeException failure) {
          log.error("event=cost_order_dlq_reconciliation_failed messageId={}", message.getMessageId(), failure);
          failures.add(new SQSBatchResponse.BatchItemFailure(message.getMessageId()));
          stopped = true;
        }
        try {
          notification.accept(message.getMessageId(), reconciled);
        } catch (RuntimeException failure) {
          log.warn("event=cost_order_dlq_notification_failed messageId={} errorType={}",
              message.getMessageId(), failure.getClass().getSimpleName());
        }
      }
    }
    return new SQSBatchResponse(failures);
  }
}
