package com.memecommerce.platform.aws.s3;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import java.util.List;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

class S3ObjectStorageTest {
  private final S3Client client = mock(S3Client.class);
  private final S3ObjectStorage storage = new S3ObjectStorage(client);

  @Test
  void missingObjectRemainsFalseForExistsAnd404ForHead() {
    var failure = S3Exception.builder().statusCode(404).message("missing").build();
    when(client.headObject(any(HeadObjectRequest.class))).thenThrow(failure);
    assertFalse(storage.exists("bucket", "key"));
    var exception = assertThrows(GlobalCustomException.class, () -> storage.head("bucket", "key"));
    assertEquals(404, exception.getHttpStatus());
    assertEquals(GlobalExceptionCode.S3_OBJECT_NOT_FOUND.getErrorCode(), exception.getErrorCode());
    assertSame(failure, exception.getCause());
  }

  @Test
  void accessFailureIsNotReportedAsMissingOrInvalidInput() {
    var failure = S3Exception.builder().statusCode(403).message("private aws detail").build();
    when(client.headObject(any(HeadObjectRequest.class))).thenThrow(failure);
    var exception = assertThrows(GlobalCustomException.class, () -> storage.exists("bucket", "key"));
    assertEquals(502, exception.getHttpStatus());
    assertEquals(GlobalExceptionCode.S3_OPERATION_FAILED.getErrorCode(), exception.getErrorCode());
    assertSame(failure, exception.getCause());
    assertFalse(exception.getMessage().contains("private aws detail"));
  }

  @Test
  void batchFailurePreservesCauseAndStillAttemptsRemainingKeys() {
    var failure = S3Exception.builder().statusCode(503).message("retry").build();
    when(client.putObject(any(PutObjectRequest.class), any(RequestBody.class))).thenThrow(failure);
    var exception = assertThrows(GlobalCustomException.class,
        () -> storage.putBatch("bucket", List.of("a", "b"), 2));
    assertSame(failure, exception.getCause());
    verify(client, times(2)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
  }
}
