package com.memecommerce.emoji.app;

import com.memecommerce.emoji.app.policy.EmojiPolicies;
import com.memecommerce.emoji.app.support.ApproveEmojiPackNotificationSender;
import com.memecommerce.emoji.app.support.EmojiFileCleanupSupport;
import com.memecommerce.emoji.app.support.EmojiFileCommandSupport;
import com.memecommerce.emoji.app.support.PatchEmojiImageCommandSupport;
import com.memecommerce.emoji.app.support.PatchEmojiImagePlan;
import com.memecommerce.emoji.app.support.PatchEmojiImagePlanBuilder;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.app.PatchEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiCommandServiceV1;
import com.memecommerce.emoji.port.service.EmojiQueryServiceV1;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiRequest;
import com.memecommerce.emoji.port.usecase.request.ReplacePrimaryEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.response.ApproveEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiImageResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.ReplacePrimaryEmojiImageResponse;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserFileIdentitySnapshot;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class PatchEmojiApplicationServiceImplV1 implements PatchEmojiApplicationServiceV1 {

  private final EmojiPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final EmojiQueryServiceV1 emojiQueryService;
  private final EmojiCommandServiceV1 emojiCommandService;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  @Override
  public PatchEmojiResponse patch(PatchEmojiRequest request) {
    // 1) 수정 대상 이모지 팩 조회
    EmojiPack before = emojiQueryService.getById(request.getEmojiId());

    // 2) 요청 사용자 파일 식별 정보 조회
    UserFileIdentitySnapshot userFileIdentitySnapshot =
        userQueryOutboundPort.getUserFileIdentitySnapshot(request.getSub());

    // 3) 이모지 팩 수정 권한 및 요청 값 검증
    policies.validatePatch(request, userFileIdentitySnapshot, before);

    // 4) 이미지 변경 요청을 파일 생성/삭제 계획으로 변환
    PatchEmojiImagePlan patchEmojiImagePlan =
        PatchEmojiImagePlanBuilder.build(
            fileOutboundPort, before, userFileIdentitySnapshot, request.getEmojiImageRequests());

    // 5) 기존 값과 요청 값을 병합해 이모지 팩 수정 Command 생성
    PatchEmojiPackCommand patchEmojiPackCommand = PatchEmojiPackCommand.of(
        request.getEmojiId(),
        request.getSub(),
        request.getName() == null ? before.getName() : request.getName(),
        request.getDescription() == null ? before.getDescription() : request.getDescription(),
        patchEmojiImagePlan.getEmojiImageCommands(),
        before.getVer());

    EmojiPack patchedEmojiPack;
    try {
      // 6) 이모지 팩 수정 처리
      patchedEmojiPack = emojiCommandService.patch(patchEmojiPackCommand);
    } catch (RuntimeException e) {
      // 7) 수정 실패 시 새로 생성된 파일 정리
      EmojiFileCleanupSupport.cleanupQuietly(
          fileOutboundPort, userFileIdentitySnapshot.getSub(), patchEmojiImagePlan.getNewFileKeys(),
          log);
      throw e;
    }

    // 8) 수정 성공 후 더 이상 사용하지 않는 기존 파일 정리
    EmojiFileCleanupSupport.cleanupQuietly(
        fileOutboundPort, userFileIdentitySnapshot.getSub(), patchEmojiImagePlan.getOldFileKeys(),
        log);

    // 9) 수정된 이모지 팩 응답 반환
    return PatchEmojiResponse.from(patchedEmojiPack);
  }

  @Override
  public ApproveEmojiPackResponse approve(ApproveEmojiPackRequest request) {
    // 1) 승인 요청 사용자 식별 정보 조회
    UserIdentitySnapshot identitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 승인 대상 이모지 팩 조회
    EmojiPack before = emojiQueryService.getById(request.getId());

    // 3) 이모지 팩 승인 권한 및 승인 요청 값 검증
    policies.validateApprove(request, identitySnapshot, before);

    // 4) 승인 요청을 Command로 변환 후 이모지 팩 승인 처리
    EmojiPack after =
        emojiCommandService.approve(ApproveEmojiPackCommand.from(request, before));

    // 5) 승인 결과 알림 전송
    ApproveEmojiPackNotificationSender.sendQuietly(
        notificationCommandOutboundPort, userQueryOutboundPort, after, log);

    // 6) 승인된 이모지 팩 응답 반환
    return ApproveEmojiPackResponse.from(after);
  }

  @Override
  public PatchEmojiImageResponse patchImage(PatchEmojiImageFileRequest request) {
    // 1) 이미지 수정 대상 이모지 팩 조회
    EmojiPack before = emojiQueryService.getById(request.getEmojiId());

    // 2) 요청 사용자 파일 식별 정보 조회
    UserFileIdentitySnapshot userFileIdentitySnapshot =
        userQueryOutboundPort.getUserFileIdentitySnapshot(request.getSub());

    // 3) 이미지 수정 권한 및 요청 값 검증
    policies.validatePatchImage(request, userFileIdentitySnapshot, before);

    // 4) 수정 대상 이미지 참조 조회
    EmojiImageRef targetImageRef =
        PatchEmojiImageCommandSupport.findTargetImageRef(before, request.getImageId());

    // 5) 교체할 신규 이미지 파일 생성
    List<FileSnapshot> newFileSnapshots = fileOutboundPort.createEmojiImageFiles(
        EmojiFileCommandSupport.toCreateEmojiFileCommandForPatchImage(
            userFileIdentitySnapshot, request));

    // 6) 생성된 파일 결과 검증
    policies.validatePatchImageCreatedFileSnapshots(newFileSnapshots);

    // 7) 단일 이미지 수정 요청 결과로 사용할 신규 파일 스냅샷 추출
    FileSnapshot newFileSnapshot = newFileSnapshots.get(0);

    // 8) 기존 이미지 참조와 신규 파일 정보를 기반으로 이미지 수정 Command 생성
    PatchEmojiPackImageCommand patchEmojiPackImageCommand = PatchEmojiPackImageCommand.of(
        request.getEmojiId(),
        request.getSub(),
        before.getName(),
        before.getDescription(),
        request.getImageId(),
        PatchEmojiImageCommandSupport.toPatchEmojiImageCommandsForPatchImage(
            before, request, newFileSnapshot, targetImageRef),
        before.getVer());

    EmojiImageRef patchedEmojiImageRef;
    try {
      // 9) 이모지 이미지 수정 처리
      patchedEmojiImageRef = emojiCommandService.patchImage(patchEmojiPackImageCommand);
    } catch (RuntimeException re) {
      // 10) 수정 실패 시 새로 생성된 이미지 파일 정리
      EmojiFileCleanupSupport.cleanupQuietly(
          fileOutboundPort, userFileIdentitySnapshot.getSub(),
          List.of(newFileSnapshot.getKey()), log);
      throw re;
    }

    // 11) 수정 성공 후 더 이상 사용하지 않는 기존 이미지 파일 정리
    EmojiFileCleanupSupport.cleanupQuietly(
        fileOutboundPort, userFileIdentitySnapshot.getSub(),
        List.of(targetImageRef.getFileKey()), log);

    // 12) 수정된 이미지 응답 반환
    return PatchEmojiImageResponse.from(patchedEmojiImageRef);
  }

  @Override
  public ReplacePrimaryEmojiImageResponse replacePrimaryImage(
      ReplacePrimaryEmojiImageRequest request) {
    // 1) 대표 이미지 변경 대상 이모지 팩 조회
    EmojiPack before = emojiQueryService.getById(request.getEmojiPackId());

    // 2) 대표 이미지 변경 권한 및 요청 값 검증
    policies.validateReplacePrimaryImage(request, before);

    // 3) 새 대표 이미지로 지정할 이미지 참조 조회
    EmojiImageRef targetImageRef =
        PatchEmojiImageCommandSupport.findTargetImageRef(before, request.getEmojiImageId());

    // 4) 이미 대표 이미지인 경우 추가 수정 없이 현재 상태 반환
    if (Boolean.TRUE.equals(targetImageRef.isPrimary())) {
      return ReplacePrimaryEmojiImageResponse.from(before.getId(), targetImageRef);
    }

    // 5) 기존 대표 이미지 해제 및 신규 대표 이미지 지정 Command 목록 생성
    List<PatchEmojiImageCommand> imageCommands =
        PatchEmojiImageCommandSupport.toReplacePrimaryImageCommands(
            before, request.getEmojiImageId());

    // 6) 대표 이미지 변경 처리
    EmojiImageRef primaryImageRef = emojiCommandService.replacePrimaryImage(
        ReplacePrimaryEmojiImageCommand.of(
            before.getId(),
            request.getSub(),
            request.getEmojiImageId(),
            imageCommands,
            before.getVer()));

    // 7) 변경된 대표 이미지 응답 반환
    return ReplacePrimaryEmojiImageResponse.from(before.getId(), primaryImageRef);
  }
}