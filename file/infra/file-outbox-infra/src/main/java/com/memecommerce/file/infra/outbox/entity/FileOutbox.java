package com.memecommerce.file.infra.outbox.entity;

import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FileOutbox {

  private final String id;
  private final FileOutboxStatus status;
  private final String userSub;
  private final List<FileOutboxTarget> targets;
  private final FileOutboxReason reason;
  private final Instant createdAt;
  private final long attempts;

  public FileOutboxStatus getStatus() {
    return status;
  }

  public FileOutboxReason getReason() {
    return reason;
  }
}
