package com.memecommerce.file.infra.event.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.infra.event.repository.FileEventAdapterV1;
import com.memecommerce.file.port.event.usecase.result.FileOutboxWorkflowResult;
import com.memecommerce.platform.aws.s3.S3ObjectStorage;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 현재 실패·정리 동작을 확인하며 보상 정책 자체는 변경하지 않는다. */
class FileWorkflowFailureCompensationTest {
  private final FileEventAdapterV1 adapter = mock(FileEventAdapterV1.class);
  private final S3ObjectStorage storage = mock(S3ObjectStorage.class);
  private final FileOutboxProcessorServiceImplV1 service =
      new FileOutboxProcessorServiceImplV1(
          adapter, null, "queue", storage, "private", "public", null);

  @Test
  void missingUploadedObjectPreventsProgress() {
    when(storage.exists("public", "public/image.png")).thenReturn(false);
    assertThrows(
        FileCustomException.class, () -> service.requireExpectedObjectsUploaded(outbox(0)));
    verifyNoInteractions(adapter);
  }

  @Test
  void failuresBelowLimitKeepRetryableOutboxAndDoNotDeleteFiles() {
    service.failWorkflow(outbox(2), new IllegalStateException("failed"));
    verify(adapter).failOutbox("outbox", 3L, "failed");
    verify(adapter, never()).terminalFailOutbox(anyString());
    verify(adapter, never()).createTerminalFailureCleanupOutbox(anyString(), anyList(), any());
    verifyNoInteractions(storage);
  }

  @Test
  void fifthFailureSchedulesSeparateS3Cleanup() {
    when(adapter.terminalFailOutbox("outbox")).thenReturn(true);
    service.failWorkflow(outbox(4), new IllegalStateException("failed"));
    verify(adapter).terminalFailOutbox("outbox");
    verify(adapter)
        .createTerminalFailureCleanupOutbox(eq("seller"), eq(List.of("public/image.png")), any());
    verifyNoInteractions(storage);
  }

  @Test
  void alreadyTerminalFailureDoesNotScheduleDuplicateCleanup() {
    when(adapter.terminalFailOutbox("outbox")).thenReturn(false);
    service.failWorkflow(outbox(4), new IllegalStateException("failed"));
    verify(adapter, never()).createTerminalFailureCleanupOutbox(anyString(), anyList(), any());
  }

  private static FileOutboxWorkflowResult outbox(long attempts) {
    return FileOutboxWorkflowResult.builder()
        .id("outbox")
        .userSub("seller")
        .attempts(attempts)
        .expectedObjectKeys(List.of("public/image.png"))
        .build();
  }
}
