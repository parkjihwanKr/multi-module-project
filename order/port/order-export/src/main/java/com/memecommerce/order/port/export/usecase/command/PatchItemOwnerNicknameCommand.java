package com.memecommerce.order.port.export.usecase.command;

public final class PatchItemOwnerNicknameCommand {

  private final String itemOwnerSub;
  private final String itemOwnerNickname;

  private PatchItemOwnerNicknameCommand(String itemOwnerSub, String itemOwnerNickname) {
    if (itemOwnerSub == null || itemOwnerSub.isBlank()) {
      throw new IllegalArgumentException("itemOwnerSub is required");
    }
    if (itemOwnerNickname == null || itemOwnerNickname.isBlank()) {
      throw new IllegalArgumentException("itemOwnerNickname is required");
    }
    this.itemOwnerSub = itemOwnerSub;
    this.itemOwnerNickname = itemOwnerNickname;
  }

  public static PatchItemOwnerNicknameCommand of(String itemOwnerSub, String itemOwnerNickname) {
    return new PatchItemOwnerNicknameCommand(itemOwnerSub, itemOwnerNickname);
  }

  public String getItemOwnerSub() {
    return itemOwnerSub;
  }

  public String getItemOwnerNickname() {
    return itemOwnerNickname;
  }
}
