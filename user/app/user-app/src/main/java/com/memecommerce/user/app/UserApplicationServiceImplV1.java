package com.memecommerce.user.app;

import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.user.ReplaceRoleProofFilesCommand;
import com.memecommerce.file.port.usecase.command.user.ReplaceUserFileCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.user.app.plan.PatchUserPlan;
import com.memecommerce.user.app.policy.PatchUserPolicyV1;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.app.UserApplicationServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.port.usecase.general.command.PatchUserRoleCommand;
import com.memecommerce.user.port.usecase.general.request.PatchRoleRequest;
import com.memecommerce.user.port.usecase.general.request.PatchUserRequest;
import com.memecommerce.user.port.usecase.general.request.SoftDeleteOrRestoreRequest;
import com.memecommerce.user.port.usecase.general.response.GetUserResponse;
import com.memecommerce.user.port.usecase.general.response.PatchRoleResponse;
import com.memecommerce.user.port.usecase.general.response.PatchUserResponse;
import com.memecommerce.user.port.usecase.general.response.TouchLastLoginUserResponse;
import com.memecommerce.user.port.usecase.general.result.UserFileSnapshotResult;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserApplicationServiceImplV1 implements UserApplicationServiceV1 {
  private final UserServiceV1 userService;
  private final FileOutboundPortV1 fileOutboundPort;
  private final PatchUserPolicyV1 patchUserPolicy;

  @Override
  public GetUserResponse get(String sub) {
    // 1) 사용자 정보 조회
    User user = userService.get(sub);

    // 2) 응답 반환
    return GetUserResponse.from(user);
  }

  @Override
  public TouchLastLoginUserResponse touchLastLogin(String sub) {
    // 1) 유저 조회

    // 2) PostAuth 이후 사용자 마지막 로그인 시간 갱신
    User after = userService.touchLastLogin(sub);

    // 3) 응답 반환
    return TouchLastLoginUserResponse.from(after);
  }

  @Override
  public PatchUserResponse patch(PatchUserRequest request) {
    // 1) 사용자 존재 확인
    User before = userService.get(request.getSub());

    // 2) 수정 정책 분기
    boolean nicknameAvailable =
        !hasText(request.getNickname()) || userService.isNicknameAvailable(request.getNickname());
    PatchUserPlan plan = patchUserPolicy.plan(request, before, nicknameAvailable);

    // 3) 사용자 정보 수정
    User after = userService.patch(plan.getCommand());

    // 4) 프로필 파일 메타 동기화
    if (plan.isNicknameChanged()) {
      fileOutboundPort.replaceUserFile(
          ReplaceUserFileCommand.of(after.getSub(), after.getPubId(), after.getNickname()));
    }

    // 5) 응답 반환
    return PatchUserResponse.from(after);
  }

  @Override
  public PatchRoleResponse patchRole(PatchRoleRequest request) {
    User before = userService.get(request.getSub());

    // 1) 사용자 role 변경 요청
    User user = userService.patchRole(
        PatchUserRoleCommand.of(before.getSub(), request.getRole()));

    // 2) role 변경 증빙 파일 교체
    List<FileSnapshot> fileSnapShotList =
        fileOutboundPort.replaceRoleProofFiles(
            ReplaceRoleProofFilesCommand.of(
                request.getSub(),
                request.getS3ObjectMetas(),
                user.getPubId(),
                user.getNickname()));

    // 3) 파일 스냅샷 변환
    List<UserFileSnapshotResult> userFileSnapshotResultList =
        getUserFileSnapshotResultList(fileSnapShotList);

    // 4) 응답 반환
    return PatchRoleResponse.of(
        user.getRole().getAuthority(),
        user.getStatus(),
        user.getNickname(),
        userFileSnapshotResultList);
  }

  @Override
  public void softDeleteOrRestore(SoftDeleteOrRestoreRequest request) {
    // 1) 유저 조회
    String validSub = userService.get(request.getSub()).getSub();

    // 2) flags에 따른 softDelete/Restore 요청
    if (request.isFlags()) userService.softDelete(validSub);
    else userService.restore(validSub);
  }

  private List<UserFileSnapshotResult> getUserFileSnapshotResultList(
      List<FileSnapshot> fileSnapshotList) {
    List<UserFileSnapshotResult> userFileSnapshotResultList = new ArrayList<>();
    for (FileSnapshot fileSnapshot : fileSnapshotList) {
      userFileSnapshotResultList.add(
          UserFileSnapshotResult.of(
              fileSnapshot.getId(),
              fileSnapshot.getKey(),
              fileSnapshot.getSize(),
              fileSnapshot.getCreatedAt(),
              fileSnapshot.getContentType()));
    }
    return userFileSnapshotResultList;
  }

  private boolean hasText(String value) {
    return value != null && !value.isBlank();
  }
}
