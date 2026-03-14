package com.memecommerce.user.port.usecase.general.result;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PatchRoleResult {
  private String newRole;
  private String status;
  private String nickname;
  // private List<String> newCertKeyList;
  private List<UserFileSnapshotResult> UserFileSnapshotResultList;

  public static PatchRoleResult of(
      String newRole, String status, String nickname, List<UserFileSnapshotResult> UserFileSnapshotResultList){
    return PatchRoleResult.builder()
        .newRole(newRole)
        .status(status)
        .nickname(nickname)
        .UserFileSnapshotResultList(UserFileSnapshotResultList)
        .build();
  }
}
