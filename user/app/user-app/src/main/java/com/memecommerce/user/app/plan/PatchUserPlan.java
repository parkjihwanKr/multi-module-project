package com.memecommerce.user.app.plan;

import com.memecommerce.user.port.usecase.general.command.PatchUserCommand;
import lombok.Getter;

@Getter
public final class PatchUserPlan {
  private final PatchUserCommand command;
  private final boolean nicknameChanged;

  private PatchUserPlan(PatchUserCommand command, boolean nicknameChanged) {
    this.command = command;
    this.nicknameChanged = nicknameChanged;
  }

  public static PatchUserPlan of(PatchUserCommand command, boolean nicknameChanged) {
    return new PatchUserPlan(command, nicknameChanged);
  }
}
