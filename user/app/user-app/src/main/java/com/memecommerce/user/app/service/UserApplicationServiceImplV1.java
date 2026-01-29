package com.memecommerce.user.app.service;

import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.service.UserApplicationServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.port.usecase.command.PatchRoleCommand;
import com.memecommerce.user.port.usecase.result.PatchRoleResult;
import com.memecommerce.user.port.usecase.result.UserFileSnapshotResult;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserApplicationServiceImplV1 implements UserApplicationServiceV1 {
  private final UserServiceV1 userService;
  private final FileOutboundPortV1 fileOutboundPort;

  @Override
  public PatchRoleResult patchRoleAndReturn(PatchRoleCommand command) {
    User user = userService.patchRoleAndReturn(command.getSub(), command.getRole());
    List<FileSnapshot> fileSnapShotList = fileOutboundPort.replaceRoleProof(
        command.getSub(), command.getFileKeyList(), user.getNickname());
    List<UserFileSnapshotResult> userFileSnapshotResultList
        = getUserFileSnapshotResultList(fileSnapShotList);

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
