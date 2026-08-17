package com.memecommerce.product.port.export.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchProductStatusCommand {
  private final String id;
  private final String previousStatus;
  private final String nextStatus;

  @Builder
  private PatchProductStatusCommand(
      String id, String previousStatus, String nextStatus) {
    this.id = id;
    this.previousStatus = previousStatus;
    this.nextStatus = nextStatus;
  }

  public static PatchProductStatusCommand of(
      String id, String previousStatus, String nextStatus) {
    return PatchProductStatusCommand.builder()
        .id(id)
        .previousStatus(previousStatus)
        .nextStatus(nextStatus)
        .build();
  }
}
