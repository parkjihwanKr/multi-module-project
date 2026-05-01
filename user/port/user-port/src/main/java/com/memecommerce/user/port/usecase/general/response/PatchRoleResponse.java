package com.memecommerce.user.port.usecase.general.response;

import com.memecommerce.user.port.usecase.general.result.UserFileSnapshotResult;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PatchRoleResponse {
  private String newRole;
  private String status;
  private String nickname;
  // 신규 인증 키 목록
  private List<UserFileSnapshotResult> UserFileSnapshotResultList;

  public static PatchRoleResponse of(
      String newRole, String status, String nickname, List<UserFileSnapshotResult> UserFileSnapshotResultList){
    return PatchRoleResponse.builder()
        .newRole(newRole)
        .status(status)
        .nickname(nickname)
        .UserFileSnapshotResultList(UserFileSnapshotResultList)
        .build();
  }
}
