package com.memecommerce.memeemoji.port.export.usecase.command;

public final class PatchMemeEmojiPackOwnerNicknameCommand {

  private final String ownerSub;
  private final String ownerNickname;

  private PatchMemeEmojiPackOwnerNicknameCommand(String ownerSub, String ownerNickname) {
    if (ownerSub == null || ownerSub.isBlank()) {
      throw new IllegalArgumentException("ownerSub is required");
    }
    if (ownerNickname == null || ownerNickname.isBlank()) {
      throw new IllegalArgumentException("ownerNickname is required");
    }
    this.ownerSub = ownerSub;
    this.ownerNickname = ownerNickname;
  }

  public static PatchMemeEmojiPackOwnerNicknameCommand of(String ownerSub, String ownerNickname) {
    return new PatchMemeEmojiPackOwnerNicknameCommand(ownerSub, ownerNickname);
  }

  public String getOwnerSub() { return ownerSub; }
  public String getOwnerNickname() { return ownerNickname; }
}
