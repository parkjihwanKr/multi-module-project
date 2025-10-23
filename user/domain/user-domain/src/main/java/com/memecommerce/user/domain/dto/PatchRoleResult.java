package com.memecommerce.user.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PatchRoleResult {
  private String oldRole;
  private String newRole;
  private String status;
  private String nickname;

  public static PatchRoleResult toPatchRoleResult(
      String oldRole, String newRole, String status, String nickname){
    return PatchRoleResult.builder()
        .oldRole(oldRole)
        .newRole(newRole)
        .status(status)
        .nickname(nickname)
        .build();
  }
}
