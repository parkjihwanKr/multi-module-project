package com.memecommerce.platform.aws.ddb;

import java.time.Duration;
import java.util.List;
import java.util.logging.Logger;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.SdkRequest;
import software.amazon.awssdk.core.interceptor.Context;
import software.amazon.awssdk.core.interceptor.ExecutionAttributes;
import software.amazon.awssdk.core.interceptor.ExecutionInterceptor;
import software.amazon.awssdk.core.metrics.CoreMetric;
import software.amazon.awssdk.core.retry.RetryPolicyContext;
import software.amazon.awssdk.core.retry.conditions.RetryCondition;
import software.amazon.awssdk.metrics.MetricCollection;
import software.amazon.awssdk.metrics.MetricPublisher;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughputExceededException;
import software.amazon.awssdk.services.dynamodb.model.ThrottlingException;
import software.amazon.awssdk.services.dynamodb.model.ThrottlingReason;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;

/** Emits SDK retry evidence without recording keys, credentials or item contents. */
final class DdbCallObservation implements ExecutionInterceptor, MetricPublisher {
  private static final Logger LOG = Logger.getLogger(DdbCallObservation.class.getName());
  private final String client;

  DdbCallObservation(String client) {
    this.client = client;
  }

  RetryCondition observe(RetryCondition delegate) {
    return new RetryCondition() {
      @Override
      public boolean shouldRetry(RetryPolicyContext context) {
        boolean retry = delegate.shouldRetry(context);
        logThrottle(context.exception(), context.originalRequest(),
            "retry_eligible=" + retry + " attempt=" + context.totalRequests());
        return retry;
      }

      @Override
      public void requestWillNotBeRetried(RetryPolicyContext context) {
        delegate.requestWillNotBeRetried(context);
      }

      @Override
      public void requestSucceeded(RetryPolicyContext context) {
        delegate.requestSucceeded(context);
      }
    };
  }

  @Override
  public void onExecutionFailure(Context.FailedExecution context, ExecutionAttributes attributes) {
    logThrottle(context.exception(), context.request(), "outcome=failed");
  }

  private void logThrottle(Throwable failure, SdkRequest request, String outcome) {
    if (!(failure instanceof AwsServiceException aws)) return;
    boolean transactionThrottle = failure instanceof TransactionCanceledException transaction
        && transaction.cancellationReasons().stream().anyMatch(reason ->
            "ThrottlingError".equals(reason.code()) || "ProvisionedThroughputExceeded".equals(reason.code()));
    if (!aws.isThrottlingException() && !transactionThrottle
        && !(failure instanceof ThrottlingException)
        && !(failure instanceof ProvisionedThroughputExceededException)) return;

    List<ThrottlingReason> reasons = failure instanceof ThrottlingException throttle
        ? throttle.throttlingReasons()
        : failure instanceof ProvisionedThroughputExceededException exceeded
            ? exceeded.throttlingReasons() : List.of();
    String reason = reasons.isEmpty() && transactionThrottle ? "TransactionThrottled"
        : reasons.stream().map(value -> value.reason() + "@" + value.resource()).toList().toString();
    String code = aws.awsErrorDetails() == null ? failure.getClass().getSimpleName()
        : aws.awsErrorDetails().errorCode();
    String operation = request == null ? "-" : request.getClass().getSimpleName();
    String index = request == null ? "-" : request.getValueForField("IndexName", String.class).orElse("-");
    LOG.warning(() -> "event=ddb_throttled client=" + client + " operation=" + operation
        + " table=" + tables(request) + " index=" + index + " awsRequestId=" + aws.requestId() + " code=" + code
        + " reasons=" + reason + " " + outcome);
  }

  private static String tables(SdkRequest request) {
    if (request instanceof TransactWriteItemsRequest transaction) {
      return transaction.transactItems().stream().map(item -> {
        if (item.put() != null) return item.put().tableName();
        if (item.update() != null) return item.update().tableName();
        if (item.delete() != null) return item.delete().tableName();
        return item.conditionCheck() == null ? "-" : item.conditionCheck().tableName();
      }).distinct().toList().toString();
    }
    return request == null ? "-" : request.getValueForField("TableName", String.class).orElse("-");
  }

  @Override
  public void publish(MetricCollection metrics) {
    int retries = metrics.metricValues(CoreMetric.RETRY_COUNT).stream().findFirst().orElse(0);
    boolean success = metrics.metricValues(CoreMetric.API_CALL_SUCCESSFUL).stream().findFirst().orElse(false);
    if (retries == 0 && success) return;
    String operation = metrics.metricValues(CoreMetric.OPERATION_NAME).stream().findFirst().orElse("-");
    long elapsedMs = metrics.metricValues(CoreMetric.API_CALL_DURATION).stream().findFirst()
        .orElse(Duration.ZERO).toMillis();
    LOG.info(() -> "event=ddb_call_result client=" + client + " operation=" + operation
        + " retries=" + retries + " success=" + success + " elapsedMs=" + elapsedMs);
  }

  @Override
  public void close() {}
}

