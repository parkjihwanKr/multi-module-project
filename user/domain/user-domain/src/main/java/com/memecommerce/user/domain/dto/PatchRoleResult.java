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
  private String nickname;

  public static PatchRoleResult toPatchRoleResult(
      String oldRole, String newRole, String nickname){
    return PatchRoleResult.builder()
        .oldRole(oldRole)
        .newRole(newRole)
        .nickname(nickname)
        .build();
  }
}
