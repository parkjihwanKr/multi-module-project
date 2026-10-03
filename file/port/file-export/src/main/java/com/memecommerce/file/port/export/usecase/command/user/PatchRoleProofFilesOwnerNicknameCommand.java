package com.memecommerce.file.port.export.usecase.command.user;

public final class PatchRoleProofFilesOwnerNicknameCommand {

  private final String sub;
  private final String ownerNickname;

  private PatchRoleProofFilesOwnerNicknameCommand(String sub, String ownerNickname) {
    if (sub == null || sub.isBlank()) {
      throw new IllegalArgumentException("sub is required");
    }
    if (ownerNickname == null || ownerNickname.isBlank()) {
      throw new IllegalArgumentException("ownerNickname is required");
    }
    this.sub = sub;
    this.ownerNickname = ownerNickname;
  }

  public static PatchRoleProofFilesOwnerNicknameCommand of(String sub, String ownerNickname) {
    return new PatchRoleProofFilesOwnerNicknameCommand(sub, ownerNickname);
  }

  public String getSub() {
    return sub;
  }

  public String getOwnerNickname() {
    return ownerNickname;
  }
}
