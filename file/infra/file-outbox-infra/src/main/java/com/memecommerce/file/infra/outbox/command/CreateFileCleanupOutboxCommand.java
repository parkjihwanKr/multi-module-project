package com.memecommerce.file.infra.outbox.command;

import com.memecommerce.file.infra.outbox.entity.FileOutboxReason;
import com.memecommerce.file.infra.outbox.entity.FileOutboxStatus;
import com.memecommerce.file.infra.outbox.entity.FileOutboxTarget;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateFileCleanupOutboxCommand {

  private final String id;
  private final String status;
  private final String userSub;
  private final List<FileOutboxTarget> targets;
  private final String reason;
  private final Instant now;

  public CreateFileCleanupOutboxCommand(
      String id,
      String status,
      String userSub,
      List<FileOutboxTarget> targets,
      String reason,
      Instant now) {
    this.id = id;
    this.status = status;
    this.userSub = userSub;
    this.targets = targets == null ? List.of() : List.copyOf(targets);
    this.reason = reason;
    this.now = now;
  }

  public static CreateFileCleanupOutboxCommand of(
      String userSub,
      List<FileOutboxTarget> targets,
      Instant now) {
    return of(userSub, targets, FileOutboxReason.UNKNOWN, now);
  }

  public static CreateFileCleanupOutboxCommand of(
      String userSub,
      List<FileOutboxTarget> targets,
      FileOutboxReason reason,
      Instant now) {
    return CreateFileCleanupOutboxCommand.builder()
        .id(UUID.randomUUID().toString())
        .status(FileOutboxStatus.PENDING.getCode())
        .userSub(userSub)
        .targets(targets == null ? List.of() : List.copyOf(targets))
        .reason(reason == null ? FileOutboxReason.UNKNOWN.getCode() : reason.getCode())
        .now(now == null ? Instant.now() : now)
        .build();
  }

  public static CreateFileCleanupOutboxCommand of(
      String userSub,
      List<FileOutboxTarget> targets,
      String reason,
      Instant now) {
    return of(userSub, targets, FileOutboxReason.from(reason), now);
  }
}