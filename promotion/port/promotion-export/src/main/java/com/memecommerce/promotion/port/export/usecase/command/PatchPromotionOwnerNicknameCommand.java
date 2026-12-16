package com.memecommerce.promotion.port.export.usecase.command;

public final class PatchPromotionOwnerNicknameCommand {

  private final String userSub;
  private final String ownerNickname;

  private PatchPromotionOwnerNicknameCommand(String userSub, String ownerNickname) {
    if (userSub == null || userSub.isBlank()) {
      throw new IllegalArgumentException("userSub is required");
    }
    if (ownerNickname == null || ownerNickname.isBlank()) {
      throw new IllegalArgumentException("ownerNickname is required");
    }
    this.userSub = userSub;
    this.ownerNickname = ownerNickname;
  }

  public static PatchPromotionOwnerNicknameCommand of(String userSub, String ownerNickname) {
    return new PatchPromotionOwnerNicknameCommand(userSub, ownerNickname);
  }

  public String getUserSub() { return userSub; }
  public String getOwnerNickname() { return ownerNickname; }
}
