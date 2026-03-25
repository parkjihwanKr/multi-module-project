package com.memecommerce.file.port.repository;

import com.memecommerce.file.port.usecase.command.CreateFileCleanupOutboxCommand;
import com.memecommerce.file.port.usecase.result.GetFileOutboxResult;
import java.time.Instant;
import java.util.List;

public interface FileCleanupOutboxRepositoryV1 {
  // void put(FileCleanupOutbox outbox);
  // List<FileCleanupOutbox> listPending(int limit, Instant now);
  void put(CreateFileCleanupOutboxCommand command);
  List<GetFileOutboxResult> listPending(int limit, Instant now);
  void markProcessing(String id);
  void markDone(String id);
  void markFailedAndBackoff(String id, long attempts, Instant nextRetryAt, String message);
}
