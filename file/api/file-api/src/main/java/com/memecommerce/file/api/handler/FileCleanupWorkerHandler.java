package com.memecommerce.file.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.service.FileServiceV1;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileCleanupWorkerHandler implements RequestHandler<Object, Object> {

  private final FileCleanupOutboxRepositoryV1 outboxRepo;
  private final FileServiceV1 fileService;

  @Override
  public Object handleRequest(Object input, Context context) {
    var now = Instant.now();
    var items = outboxRepo.listPending(50, now);

    for (var item : items) {
      try {
        outboxRepo.markProcessing(item.getId());

        fileService.deleteProductFiles(
            item.getUserSub(), item.getPkList(), item.getSkList());

        outboxRepo.markDone(item.getId());

      } catch (Exception e) {
        long nextAttempts = item.getAttempts() + 1;
        Instant nextRetryAt = now.plusSeconds(Math.min(3600, 10L * nextAttempts)); // 단순 백오프
        outboxRepo.markFailedAndBackoff(
            item.getId(), nextAttempts, nextRetryAt, e.getMessage());
      }
    }
    return "ok";
  }
}

