package com.memecommerce.file.infra.command;

import com.memecommerce.file.port.usecase.result.GetFileOutboxResult.Target;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class FileCleanupCommand {
  private final String sub;
  private final List<Target> targets;

  @Builder
  private FileCleanupCommand(String sub, List<Target> targets) {
    this.sub = sub;
    this.targets = targets;
  }

  public static FileCleanupCommand of(String sub, List<Target> targets) {
    return FileCleanupCommand.builder()
        .sub(sub)
        .targets(targets)
        .build();
  }
}
