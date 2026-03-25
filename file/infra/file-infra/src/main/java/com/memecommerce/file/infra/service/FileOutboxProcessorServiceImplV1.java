package com.memecommerce.file.infra.service;

import com.memecommerce.file.infra.factory.FileOutboxFactory;
import com.memecommerce.file.infra.outbox.FileOutbox;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.service.FileServiceV1;
import com.memecommerce.file.port.usecase.command.FileOutboxStreamRecord;
import com.memecommerce.file.port.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.port.usecase.result.GetFileOutboxResult;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileOutboxProcessorServiceImplV1 implements FileOutboxProcessorServiceV1 {

  private final FileCleanupOutboxRepositoryV1 outboxRepo;
  private final FileServiceV1 fileService;

  // Outbox 신규 생성(INSERT) 을 트리거로 “가능하면 즉시 처리”하는 fast-path
  @Override
  public void stream(PublishFileOutboxToQueueCommand command) {
    if (command == null || command.records() == null || command.records().isEmpty())
      return;

    Instant now = Instant.now();

    for (FileOutboxStreamRecord r : command.records()) {
      if (r == null || r.id() == null) continue;

      FileOutbox outbox = toDomainFromStreamRecord(r);
      if (outbox == null || outbox.getId() == null) continue;

      processOne(outbox, now);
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

  /**
   * Converter가 payload에 넣어준 표준키(userSub/pkList/skList/attempts)만 신뢰해서 복원.
   */
  @SuppressWarnings("unchecked")
  private static FileOutbox toDomainFromStreamRecord(FileOutboxStreamRecord r) {
    String id = r.id();
    Map<String, Object> payload = r.payload();
    if (payload == null) payload = Map.of();

    String userSub = asString(payload.get("userSub"));
    List<String> pkList = asStringList(payload.get("pkList"));
    List<String> skList = asStringList(payload.get("skList"));
    long attempts = asLong(payload.get("attempts"), 0L);

    return FileOutboxFactory.of(id, userSub, pkList, skList, attempts);
  }

  private static String asString(Object v) {
    return (v == null) ? null : String.valueOf(v);
  }

  private static long asLong(Object v, long defaultValue) {
    if (v == null) return defaultValue;
    if (v instanceof Number n) return n.longValue();
    try { return Long.parseLong(String.valueOf(v)); }
    catch (Exception ignore) { return defaultValue; }
  }

  private static List<String> asStringList(Object v) {
    if (v == null) return List.of();
    if (v instanceof List<?> list) {
      List<String> out = new ArrayList<>();
      for (Object x : list) if (x != null) out.add(String.valueOf(x));
      return out;
    }
    return List.of(String.valueOf(v));
  }
}
