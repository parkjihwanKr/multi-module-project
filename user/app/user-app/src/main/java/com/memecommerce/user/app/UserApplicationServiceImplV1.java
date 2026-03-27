package com.memecommerce.user.app;

import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.user.ReplaceRoleProofFilesCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.app.UserApplicationServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.port.usecase.general.command.PatchRoleCommand;
import com.memecommerce.user.port.usecase.general.result.PatchRoleResult;
import com.memecommerce.user.port.usecase.general.result.UserFileSnapshotResult;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserApplicationServiceImplV1 implements UserApplicationServiceV1 {
  private final UserServiceV1 userService;
  private final FileOutboundPortV1 fileOutboundPort;

  @Override
  public PatchRoleResult requestPatchRoleAndReturn(PatchRoleCommand command) {
    // 1) User role 변경 -> 실제로 Role이 변경되지 않음 : User가 하는 요청이기 때문
    User user = userService.requestPatchRoleAndReturn(command.getSub(), command.getRole());

    // 여기서 유저 롤이 변경됨으로써,
    // 2) User role 변경에 따른 증명서를 S3 업로드 및 File DDB에 메타데이터 저장
    List<FileSnapshot> fileSnapShotList
        = fileOutboundPort.replaceRoleProofFiles(
            ReplaceRoleProofFilesCommand.of(
                command.getSub(), command.getS3ObjectMetas(), user.getPubId(), user.getNickname()));

    // 3) UserFileSnapshotResult로 변환
    List<UserFileSnapshotResult> userFileSnapshotResultList
        = getUserFileSnapshotResultList(fileSnapShotList);

    // 4) 응답 뷰
    return PatchRoleResult.of(
        user.getRole().getAuthority(), user.getStatus(),
        user.getNickname(), userFileSnapshotResultList);
  }


  private List<UserFileSnapshotResult> getUserFileSnapshotResultList(
      List<FileSnapshot> fileSnapshotList){
    List<UserFileSnapshotResult> userFileSnapshotResultList = new ArrayList<>();
    for(FileSnapshot fileSnapshot : fileSnapshotList){
      userFileSnapshotResultList.add(UserFileSnapshotResult.of(
          fileSnapshot.getId(), fileSnapshot.getKey(), fileSnapshot.getSize(),
          fileSnapshot.getCreatedAt(), fileSnapshot.getContentType()));
    }
    return userFileSnapshotResultList;
  }
}
