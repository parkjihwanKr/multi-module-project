package com.memecommerce.file.contract.event;

import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class FileOutboxQueueMessage {
  private final String outboxId;
  private final String fileId;
  private final String eventType;
  private final String reason;
  private final Map<String, Object> payload;

  @Builder
  public FileOutboxQueueMessage(
      String outboxId,
      String fileId,
      String eventType,
      String reason,
      Map<String, Object> payload) {
    this.outboxId = outboxId;
    this.fileId = fileId;
    this.eventType = eventType;
    this.reason = reason;
    this.payload = payload;
  }

  public static FileOutboxQueueMessage of(
      String outboxId,
      String fileId,
      String eventType,
      String reason,
      Map<String, Object> payload) {
    return FileOutboxQueueMessage.builder()
        .outboxId(outboxId)
        .fileId(fileId)
        .eventType(eventType)
        .reason(reason)
        .payload(payload)
        .build();
  }
}
