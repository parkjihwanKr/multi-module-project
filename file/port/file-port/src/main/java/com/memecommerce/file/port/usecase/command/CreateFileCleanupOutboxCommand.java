package com.memecommerce.file.port.usecase.command;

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
  private final List<String> pkList;
  private final List<String> skList;
  private final String reason;
  private final Instant now;
  public CreateFileCleanupOutboxCommand(
      String id, String status, String userSub,
      List<String> pkList, List<String> skList,String reason, Instant now) {
    this.id = id;
    this.status = status;
    this.userSub = userSub;
    this.pkList = pkList;
    this.skList = skList;
    this.reason = reason;
    this.now = now;
  }

  public static CreateFileCleanupOutboxCommand of(
      String userSub, List<String> pkList, List<String> skList, Instant now) {
    return CreateFileCleanupOutboxCommand.builder()
        .id(UUID.randomUUID().toString())
        .status("PENDING") // FileOutboxStatus.PENDING
        .userSub(userSub)
        .pkList(pkList)
        .skList(skList)
        .reason("PRODUCT_CREATE_FAILED")
        .now(now)
        //.attempts(0L)
        .build();
  }
}
