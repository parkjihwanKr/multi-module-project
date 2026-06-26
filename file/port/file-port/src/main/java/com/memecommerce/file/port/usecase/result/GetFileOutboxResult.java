package com.memecommerce.file.port.usecase.result;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetFileOutboxResult {

  private final String id;
  private final String userSub;
  private final List<Target> targets;
  private final String reason;
  private final long attempts;

  @Getter
  @Builder
  public static class Target {

    private final String pk;
    private final String sk;

    public static Target of(String pk, String sk) {
      return Target.builder()
          .pk(pk)
          .sk(sk)
          .build();
    }
  }
}