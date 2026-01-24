package com.memecommerce.file.port.repository;

import com.memecommerce.file.domain.outbox.FileCleanupOutbox;
import java.time.Instant;
import java.util.List;

public interface FileCleanupOutboxRepositoryV1 {
  void put(FileCleanupOutbox outbox);

  List<FileCleanupOutbox> listPending(int limit, Instant now);

  void markProcessing(String id);

  void markDone(String id);

  void markFailedAndBackoff(String id, long attempts, Instant nextRetryAt, String message);
}
