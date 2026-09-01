package com.memecommerce.user.app;

import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.file.port.export.usecase.command.user.ReplaceRoleProofFilesCommand;
import com.memecommerce.file.port.export.usecase.command.user.ReplaceUserFileCommand;
import com.memecommerce.user.app.plan.PatchUserPlan;
import com.memecommerce.user.app.policy.PatchUserPolicyV1;
import com.memecommerce.user.contract.app.UserApplicationServiceV1;
import com.memecommerce.user.contract.usecase.request.CheckNicknameRequest;
import com.memecommerce.user.contract.usecase.request.PatchRoleRequest;
import com.memecommerce.user.contract.usecase.request.PatchUserRequest;
import com.memecommerce.user.contract.usecase.request.SoftDeleteOrRestoreRequest;
import com.memecommerce.user.contract.usecase.response.CheckNicknameResponse;
import com.memecommerce.user.contract.usecase.response.GetUserResponse;
import com.memecommerce.user.contract.usecase.response.PatchRoleResponse;
import com.memecommerce.user.contract.usecase.response.PatchUserResponse;
import com.memecommerce.user.contract.usecase.result.UserFileSnapshotResult;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.port.cognito.service.CognitoUserAttributeCommandPort;
import com.memecommerce.user.port.cognito.usecase.command.UpdateCognitoUserAttributesCommand;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserApplicationServiceImplV1 implements UserApplicationServiceV1 {
  private final UserServiceV1 userService;
  private final FileOutboundPortV1 fileOutboundPort;
  private final PatchUserPolicyV1 patchUserPolicy;
  private final CognitoUserAttributeCommandPort cognitoUserAttributeCommandPort;

  @Override
  public GetUserResponse get(String sub) {
    // 1) 사용자 정보 조회
    User user = userService.get(sub);

    // 2) 응답 반환
    return GetUserResponse.of(
        user.getName(), user.getGender().getCode(), user.getNickname(),
        user.getPhoneNumber(), user.getAddress(), user.getEmail(), user.getRole().getAuthority());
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

    cognitoUserAttributeCommandPort.updateCustomAttributes(
        UpdateCognitoUserAttributesCommand.of(
            after.getSub(), after.getId(), after.getSub(), after.getRole().getAuthority(),
            after.getNickname(), after.getPubId()));

    // 4) 프로필 파일 메타 동기화
    if (plan.isNicknameChanged()) {
      fileOutboundPort.replaceUserFile(
          ReplaceUserFileCommand.of(after.getSub(), after.getPubId(), after.getNickname()));
    }

    // 5) 응답 반환
    return PatchUserResponse.of(
        after.getName(), after.getGender().getCode(), after.getNickname(),
        after.getPhoneNumber(), after.getAddress(), after.getEmail());
  }

  @Override
  public PatchRoleResponse patchRole(PatchRoleRequest request) {
    User before = userService.get(request.getSub());
    Role requestedRole = Role.fromAuthority(request.getRole());

    // 1) 판매자/일러스트레이터 신청만 허용
    if (requestedRole != Role.SELLER && requestedRole != Role.ILLUSTRATOR) {
      throw new UserCustomException(UserExceptionCode.ROLE_REQUEST_NOT_ALLOWED);
    }

    // 2) 관리자 검토용 증빙 파일 교체
    List<FileSnapshot> fileSnapShotList =
        fileOutboundPort.replaceRoleProofFiles(
            ReplaceRoleProofFilesCommand.of(
                request.getSub(),
                request.getS3ObjectMetas(),
                before.getPubId(),
                before.getNickname()));

    // 3) 파일 스냅샷 변환
    List<UserFileSnapshotResult> userFileSnapshotResultList =
        getUserFileSnapshotResultList(fileSnapShotList);

    // 4) 신청 접수 응답 반환 (실제 권한 변경은 관리자 승인 시 수행)
    return PatchRoleResponse.of(
        before.getRole().getAuthority(),
        before.getStatus(),
        before.getNickname(),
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

  @Override
  public CheckNicknameResponse checkNickname(CheckNicknameRequest request) {
    User before = userService.get(request.getSub());

    if (before.getNickname().equals(request.getNickname())) {
      return CheckNicknameResponse.from(request.getNickname());
    }

    if (!userService.isNicknameAvailable(request.getNickname()))
      throw new UserCustomException(UserExceptionCode.DUPLICATE_NICKNAME);

    return CheckNicknameResponse.from(request.getNickname());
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
