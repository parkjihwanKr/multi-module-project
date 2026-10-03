package com.memecommerce.product.port.export.usecase.command;

public final class PatchProductOwnerNicknameCommand {

  private final String userSub;
  private final String ownerNickname;

  private PatchProductOwnerNicknameCommand(String userSub, String ownerNickname) {
    if (userSub == null || userSub.isBlank()) {
      throw new IllegalArgumentException("userSub is required");
    }
    if (ownerNickname == null || ownerNickname.isBlank()) {
      throw new IllegalArgumentException("ownerNickname is required");
    }
    this.userSub = userSub;
    this.ownerNickname = ownerNickname;
  }

  public static PatchProductOwnerNicknameCommand of(String userSub, String ownerNickname) {
    return new PatchProductOwnerNicknameCommand(userSub, ownerNickname);
  }

  public String getUserSub() {
    return userSub;
  }

  public String getOwnerNickname() {
    return ownerNickname;
  }
}
