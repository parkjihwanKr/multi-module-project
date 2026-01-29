package com.memecommerce.file.infra.service;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.StreamRecord;
import com.memecommerce.file.infra.constants.FileOutboxConstants;
import com.memecommerce.file.infra.factory.FileOutboxFactory;
import com.memecommerce.file.infra.outbox.FileOutbox;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.service.FileServiceV1;
import com.memecommerce.file.port.usecase.result.GetFileOutboxResult;
import com.memecommerce.platform.adapters.core.ddb.DdbAttr;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileOutboxProcessorServiceImplV1 implements FileOutboxProcessorServiceV1 {

  private final FileCleanupOutboxRepositoryV1 outboxRepo;
  private final FileServiceV1 fileService;

  public void stream(DynamodbEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty())
      return;

    for (DynamodbEvent.DynamodbStreamRecord r : event.getRecords()) {
      if (r == null) continue;

      String eventName = r.getEventName();
      if (!"INSERT".equals(eventName) && !"MODIFY".equals(eventName)) continue;

      StreamRecord db = r.getDynamodb();
      if (db == null) continue;

      Map<String, AttributeValue> newImg = db.getNewImage();
      if (newImg == null || newImg.isEmpty()) continue;

      FileOutbox outbox = toDomainFromStreamNewImage(newImg);
      if (outbox == null || outbox.getId() == null) continue;

      processOne(outbox, Instant.now());
    }
  }

  @Override
  public void consume() {
    Instant now = Instant.now();

    List<GetFileOutboxResult> items = outboxRepo.listPending(getLimit(), now);
    for (GetFileOutboxResult item : items) {
      if (item == null || item.getId() == null) continue;
      FileOutbox outbox = FileOutboxFactory.of(item, now);
      processOne(outbox, now);
    }
  }


  private void processOne(FileOutbox item, Instant now) {
    try {
      outboxRepo.markProcessing(item.getId());
      fileService.deleteProductFiles(
          item.getUserSub(), item.getPkList(), item.getSkList());
      outboxRepo.markDone(item.getId());
    } catch (Exception e) {
      long nextAttempts = Math.max(0L, item.getAttempts()) + 1L;
      Instant nextRetryAt = now.plusSeconds(Math.min(3600, 10L * nextAttempts));
      outboxRepo.markFailedAndBackoff(
          item.getId(), nextAttempts, nextRetryAt, safeMessage(e));
    }
  }

  private int getLimit() { return 50; }

  private static String safeMessage(Exception e) {
    String m = (e == null ? "" : e.getMessage());
    if (m == null) m = "";
    return m.length() > 500 ? m.substring(0, 500) : m;
  }

  private static FileOutbox toDomainFromStreamNewImage(Map<String, AttributeValue> img) {
    String id = DdbAttr.s(img, FileOutboxConstants.ATTR_ID);
    if (id == null || id.isBlank()) return null;

    String userSub = DdbAttr.s(img, FileOutboxConstants.ATTR_USER_SUB);
    List<String> pkList = DdbAttr.ss(img, FileOutboxConstants.ATTR_PK_LIST);
    List<String> skList = DdbAttr.ss(img, FileOutboxConstants.ATTR_SK_LIST);

    Long attemptsL = DdbAttr.nLong(img, FileOutboxConstants.ATTR_ATTEMPTS);
    long attempts = attemptsL == null ? 0L : attemptsL;

    return FileOutboxFactory.of(id, userSub, pkList, skList, attempts);
  }
}
