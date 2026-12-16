package com.memecommerce.platform.aws.ddb;

import java.io.IOException;
import software.amazon.awssdk.core.exception.ApiCallAttemptTimeoutException;
import software.amazon.awssdk.core.exception.ApiCallTimeoutException;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughputExceededException;
import software.amazon.awssdk.services.dynamodb.model.RequestLimitExceededException;
import software.amazon.awssdk.services.dynamodb.model.TransactionConflictException;

/** AWS 오류를 업무 계층에 노출하지 않고 일시 장애를 구분한다. */
public final class DdbFailureClassifier {
  private DdbFailureClassifier() {}

  public static boolean isRetryable(Throwable failure) {
    if (failure instanceof DynamoDbException service) {
      return service.isThrottlingException() || service.statusCode() >= 500
          || service instanceof ProvisionedThroughputExceededException
          || service instanceof RequestLimitExceededException
          || service instanceof TransactionConflictException;
    }
    if (failure instanceof ApiCallTimeoutException || failure instanceof ApiCallAttemptTimeoutException)
      return true;
    if (failure instanceof SdkClientException client) {
      if (client.retryable()) return true;
      Throwable cause = client.getCause();
      for (int depth = 0; cause != null && depth < 16; depth++, cause = cause.getCause()) {
        if (cause instanceof IOException) return true;
      }
    }
    return false;
  }
}
