package com.memecommerce.order.adapters.lambda.burst.prepare;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.contract.retry.ExecutionBudget;
import com.memecommerce.common.contract.retry.RetryBackoff;
import com.memecommerce.common.contract.retry.RetryDeferredException;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.contract.app.BurstPrepareEmojiItemOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.ConsumeEmojiItemOrderRequest;
import com.memecommerce.order.wiring.burst.prepare.CostOptimizedBurstPrepareEmojiItemOrderWiring;
import com.memecommerce.platform.aws.sqs.SqsClients;
import com.memecommerce.platform.aws.sqs.SqsRetryVisibility;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.sqs.SqsClient;
@Slf4j
public final class ConsumeCostOptimizedBurstEmojiItemOrderQueueHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final BurstPrepareEmojiItemOrderApplicationServiceV1 applicationService;
  private final SqsClient retrySqs;
  private final String queueUrl;
  private final Clock clock;

  public ConsumeCostOptimizedBurstEmojiItemOrderQueueHandler() {
    this(
        CostOptimizedBurstPrepareEmojiItemOrderWiring.applicationService(),
        SqsClients.sqs(),
        System.getenv("EMOJI_ITEM_ORDER_QUEUE_URL"),
        Clock.systemUTC());
  }

  public ConsumeCostOptimizedBurstEmojiItemOrderQueueHandler(
      BurstPrepareEmojiItemOrderApplicationServiceV1 applicationService) {
    this(applicationService, null, null, Clock.systemUTC());
  }

  public ConsumeCostOptimizedBurstEmojiItemOrderQueueHandler(
      BurstPrepareEmojiItemOrderApplicationServiceV1 applicationService,
      SqsClient sqs,
      String queueUrl,
      Clock clock) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
    this.retrySqs = sqs;
    this.queueUrl = queueUrl;
    this.clock = clock;
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    try (var budget =
        ExecutionBudget.start(
            Duration.ofMillis(
                context == null
                    ? 29000
                    : Math.max(0, context.getRemainingTimeInMillis() - 1000)))) {
      List<SQSBatchResponse.BatchItemFailure> failures = new ArrayList<>();
      boolean stopped = false;
      long groups = event.getRecords().stream().map(message -> attribute(message, "MessageGroupId"))
          .filter(Objects::nonNull).distinct().count();
      log.info("event=burst_order_fifo_batch batchSize={} messageGroups={} invocationId={}",
          event.getRecords().size(), groups, context == null ? null : context.getAwsRequestId());
      for (SQSEvent.SQSMessage message : event.getRecords()) {
        // 1) FIFO 순서와 실행 시간을 고려하여 남은 메시지를 재전달한다.
        int remaining = context == null ? 29000 : context.getRemainingTimeInMillis();
        if (stopped || (remaining > 0 && remaining < 5000)) {
          failures.add(new SQSBatchResponse.BatchItemFailure(message.getMessageId()));
          stopped = true;
          continue;
        }
        int receives = receiveCount(message);
        long started = System.nanoTime();
        log.info("event=burst_order_fifo_receive requestId={} messageId={} receiveCount={} queueAgeMs={}",
            attribute(message, "MessageDeduplicationId"), message.getMessageId(), receives, queueAgeMs(message));
        try {
          // 2) 업무 처리와 접수 상태 기록은 app에 위임한다.
          applicationService.consume(
              ConsumeEmojiItemOrderRequest.of(message.getBody(), receives));
          log.info("event=burst_emoji_item_order_message_completed messageId={} elapsedMs={}",
              message.getMessageId(), (System.nanoTime() - started) / 1_000_000);
        } catch (RetryDeferredException deferred) {
          log.info("event=burst_order_retry_deferred messageId={} nextRetryAt={}",
              message.getMessageId(), deferred.getNextRetryAt());
          try {
            SqsRetryVisibility.defer(
                retrySqs, queueUrl, message.getReceiptHandle(), deferred.getNextRetryAt(), clock);
          } catch (BusinessException exception) {
            log.warn("주문 재시도 가시성 변경 실패 messageId={}", message.getMessageId());
          } catch (RuntimeException exception) {
            log.warn("주문 재시도 가시성 변경 실패 messageId={}", message.getMessageId());
          }
          failures.add(new SQSBatchResponse.BatchItemFailure(message.getMessageId()));
          stopped = true;
        } catch (BusinessException exception) {
          deferTransient(message);
          log.error(
              "event=burst_emoji_item_order_message_retry messageId={}", message.getMessageId(), exception);
          failures.add(new SQSBatchResponse.BatchItemFailure(message.getMessageId()));
          stopped = true;
        } catch (Exception exception) {
          deferTransient(message);
          log.error(
              "event=burst_emoji_item_order_message_retry messageId={}", message.getMessageId(), exception);
          failures.add(new SQSBatchResponse.BatchItemFailure(message.getMessageId()));
          stopped = true;
        }
      }
      return new SQSBatchResponse(failures);
    }
  }

  private void deferTransient(SQSEvent.SQSMessage message) {
    try {
      var next = clock.instant().plus(RetryBackoff.delay(Math.min(receiveCount(message), 10)));
      SqsRetryVisibility.defer(retrySqs, queueUrl, message.getReceiptHandle(), next, clock);
      log.info("event=burst_order_retry_deferred messageId={} nextRetryAt={}", message.getMessageId(), next);
    } catch (RuntimeException failure) {
      log.warn("event=cost_order_visibility_fallback_failed messageId={}", message.getMessageId(), failure);
      // 실패 목록에 남겨 기본 VisibilityTimeout 만료 후 재전달한다.
    }
  }

  private static String attribute(SQSEvent.SQSMessage message, String name) {
    return message.getAttributes() == null ? null : message.getAttributes().get(name);
  }

  private Long queueAgeMs(SQSEvent.SQSMessage message) {
    String sent = attribute(message, "SentTimestamp");
    if (sent == null) return null;
    try {
      return Math.max(0, clock.millis() - Long.parseLong(sent));
    } catch (NumberFormatException invalidTimestamp) {
      return null;
    }
  }

  private static int receiveCount(SQSEvent.SQSMessage message) {
    String count = attribute(message, "ApproximateReceiveCount");
    try {
      return count == null ? 1 : Math.max(1, Integer.parseInt(count));
    } catch (NumberFormatException exception) {
      log.warn("SQS 수신 횟수 형식이 올바르지 않습니다. messageId={}", message.getMessageId());
      return 1;
    }
  }
}
