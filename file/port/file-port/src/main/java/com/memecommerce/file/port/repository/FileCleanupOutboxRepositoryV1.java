package com.memecommerce.file.port.repository;

import com.memecommerce.file.port.usecase.command.CreateFileCleanupOutboxCommand;
import com.memecommerce.file.port.usecase.result.GetFileOutboxResult;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface FileCleanupOutboxRepositoryV1 {
  // void put(FileCleanupOutbox outbox);
  // List<FileCleanupOutbox> listPending(int limit, Instant now);
  void put(CreateFileCleanupOutboxCommand command);
  Optional<GetFileOutboxResult> getOrEmpty(String id);
  List<GetFileOutboxResult> listPending(int limit, Instant now);
  boolean markProcessingIfClaimable(String id);
  boolean markDoneIfProcessing(String id);
  boolean markFailedAndBackoffIfProcessing(
      String id, long attempts, Instant nextRetryAt, String message);
}
