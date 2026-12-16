package com.memecommerce.emoji.port.export.usecase.command;

public final class PatchEmojiPackOwnerNicknameCommand {

  private final String ownerSub;
  private final String ownerNickname;

  private PatchEmojiPackOwnerNicknameCommand(String ownerSub, String ownerNickname) {
    if (ownerSub == null || ownerSub.isBlank()) {
      throw new IllegalArgumentException("ownerSub is required");
    }
    if (ownerNickname == null || ownerNickname.isBlank()) {
      throw new IllegalArgumentException("ownerNickname is required");
    }
    this.ownerSub = ownerSub;
    this.ownerNickname = ownerNickname;
  }

  public static PatchEmojiPackOwnerNicknameCommand of(String ownerSub, String ownerNickname) {
    return new PatchEmojiPackOwnerNicknameCommand(ownerSub, ownerNickname);
  }

  public String getOwnerSub() { return ownerSub; }
  public String getOwnerNickname() { return ownerNickname; }
}
