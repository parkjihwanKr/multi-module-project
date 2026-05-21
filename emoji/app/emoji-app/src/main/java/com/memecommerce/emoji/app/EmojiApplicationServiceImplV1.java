package com.memecommerce.emoji.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.app.policy.EmojiPolicies;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiCommandServiceV1;
import com.memecommerce.emoji.port.service.EmojiQueryServiceV1;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.query.GetEmojiSummaryQuery;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.GetEmojiPackSummaryPageRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiRequest;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.response.ApproveEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.CreateEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.GetEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.GetSummarizedEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiImageResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.SoftDeleteEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.emoji.CreateEmojiFileCommand;
import com.memecommerce.file.port.usecase.command.emoji.CreateEmojiFileItemCommand;
import com.memecommerce.file.port.usecase.command.emoji.DeleteEmojiFileCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendEmojiPackCommand;
import com.memecommerce.notifcation.port.usecase.constants.NotificationConstants;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserFileIdentitySnapshot;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class EmojiApplicationServiceImplV1 implements EmojiApplicationServiceV1 {

  private final EmojiPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final EmojiQueryServiceV1 emojiQueryService;
  private final EmojiCommandServiceV1 emojiCommandService;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  @Override
  public CreateEmojiPackResponse create(CreateEmojiPackRequest request) {
    // 1) 파일 저장에 필요한 사용자 스냅샷 조회
    UserFileIdentitySnapshot userFileIdentitySnapshot =
        userQueryOutboundPort.getUserFileIdentitySnapshot(request.getSub());

    // 2) 공통 사용자 정보 + 개별 파일 목록으로 파일 생성 요청을 구성
    CreateEmojiFileCommand createEmojiFileCommand =
        toCreateEmojiFileCommand(userFileIdentitySnapshot, request.getEmojiImageRequests());

    // 3) 실제 저장된 파일 결과를 먼저 확보
    List<FileSnapshot> fileSnapshotList =
        fileOutboundPort.createEmojiImageFiles(createEmojiFileCommand);

    // 4) 저장 결과(FileSnapshot) 기준으로 이모지 이미지 커맨드를 구성
    List<CreateEmojiImageCommand> emojiImageCommands =
        toCreateEmojiImageCommands(fileSnapshotList, request.getEmojiImageRequests());

    // 5) 이모지를 생성
    CreateEmojiPackCommand emojiCommand = CreateEmojiPackCommand.of(
        request.getName(), request.getDescription(),
        request.getSub(), request.isDerivative(), emojiImageCommands);

    EmojiPack emojiPack = emojiCommandService.create(emojiCommand);

    // 6) 생성 결과를 응답으로 변환
    return CreateEmojiPackResponse.from(emojiPack);
  }

  @Override
  public GetEmojiPackResponse get(String id, String sub, String role) {
    // 1) 이모지 조회
    EmojiPack emojiPack = emojiQueryService.getById(id);

    // 2) 이모지 조회 검증
    policies.validateGet(emojiPack, sub, role);

    // 3) 반환
    return GetEmojiPackResponse.from(emojiPack);
  }

  @Override
  public PageResult<GetSummarizedEmojiPackResponse> getSummaryPage(
      GetEmojiPackSummaryPageRequest request) {
    // 1) 요약된 이모지 리스트 조회
    PageResult<GetSummarizedEmojiResult> summarizedEmojiResult
        = emojiQueryService.getSummaryPage(GetEmojiSummaryQuery.from(request));

    // 2) Result -> Response 변환
    List<GetSummarizedEmojiPackResponse> summarizedEmojiResponses =
        summarizedEmojiResult.getItems().stream()
            .map(GetSummarizedEmojiPackResponse::from)
            .toList();

    // 3) 페이지 반환
    return PageResult.of(
        summarizedEmojiResponses,
        summarizedEmojiResult.getNextCursor(),
        summarizedEmojiResult.isHasMore());
  }

  @Override
  public PatchEmojiResponse patch(PatchEmojiRequest request) {
    // 1) 수정 대상 이모지 조회
    EmojiPack before = emojiQueryService.getById(request.getEmojiId());

    // 2) 파일 저장에 필요한 사용자 스냅샷 조회
    UserFileIdentitySnapshot userFileIdentitySnapshot =
        userQueryOutboundPort.getUserFileIdentitySnapshot(request.getSub());

    // 3) 이모지 검증
    policies.validatePatch(request, userFileIdentitySnapshot, before);

    // 4) 요청 이미지가 있으면 신규 파일만 먼저 생성하고, 기존 파일 삭제는 DDB 반영 후 수행
    PatchImagePlan patchImagePlan =
        buildPatchImagePlan(before, userFileIdentitySnapshot, request.getEmojiImageRequests());

    // 5) 이모지 수정
    PatchEmojiPackCommand patchEmojiPackCommand = PatchEmojiPackCommand.of(
        request.getEmojiId(),
        request.getSub(),
        request.getName() == null ? before.getName() : request.getName(),
        request.getDescription() == null ? before.getDescription() : request.getDescription(),
        patchImagePlan.emojiImageCommands(),
        before.getVer());

    EmojiPack patchedEmojiPack;
    try {
      patchedEmojiPack = emojiCommandService.patch(patchEmojiPackCommand);
    } catch (RuntimeException e) {
      cleanupEmojiFilesQuietly(userFileIdentitySnapshot.getSub(), patchImagePlan.newFileKeys());
      throw e;
    }

    cleanupEmojiFilesQuietly(userFileIdentitySnapshot.getSub(), patchImagePlan.oldFileKeys());

    // 8) 응답 반환
    return PatchEmojiResponse.from(patchedEmojiPack);
  }

  @Override
  public ApproveEmojiPackResponse approve(ApproveEmojiPackRequest request) {
    // 1) 사용자 관리자 검증
    UserIdentitySnapshot identitySnapshot
        = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 이모지 조회
    EmojiPack before = emojiQueryService.getById(request.getId());

    // 3) 이모지 검증
    policies.validateApprove(request, identitySnapshot, before);

    // 4) 이모지 수정
    EmojiPack after
        = emojiCommandService.approve(ApproveEmojiPackCommand.from(request, before));

    // 5) 응답 반환
    sendApproveEmojiPackNotification(after);
    return ApproveEmojiPackResponse.from(after);
  }

  @Override
  public SoftDeleteEmojiPackResponse softDelete(SoftDeleteEmojiPackRequest request) {
    // 1) 이모지 조회
    EmojiPack before = emojiQueryService.getById(request.getId());

    // 2) 이모지 검증
    //  - 삭제된 이모지에 삭제 요청 / 삭제되지 않은 이모지에 삭제 취소 요청을 할 때
    if (before.getIsDeleted() == request.isFlags())
      throw new EmojiCustomException(EmojiExceptionCode.SAME_DELETE_OR_RESTORE_REQUEST);

    // 3) 요청
    //  - 저장되어있는 isDeleted를 반대로 하면 되니까, 이를 변수로 넘길 필요는 없음.
    if (request.isFlags()) emojiCommandService.softDelete(before.getId());
    else emojiCommandService.restore(before.getId());

    // 4) 소프트 딜리트 또는 재생 응답 반환
    return SoftDeleteEmojiPackResponse.noContent();
  }

  @Override
  public PatchEmojiImageResponse patchImage(PatchEmojiImageFileRequest request) {
    // 1) 수정 대상 이모지 조회
    EmojiPack before = emojiQueryService.getById(request.getEmojiId());

    // 2) 파일 저장에 필요한 사용자 스냅샷 조회
    UserFileIdentitySnapshot userFileIdentitySnapshot =
        userQueryOutboundPort.getUserFileIdentitySnapshot(request.getSub());

    // 3) 이모지 이미지 수정 검증
    policies.validatePatchImage(request, userFileIdentitySnapshot, before);
    EmojiImageRef targetImageRef = findTargetImageRef(before, request.getImageId());

    // 4) 신규 파일 생성
    List<FileSnapshot> newFileSnapshots = fileOutboundPort.createEmojiImageFiles(
        toCreateEmojiFileCommandForPatchImage(userFileIdentitySnapshot, request));
    policies.validatePatchImageCreatedFileSnapshots(newFileSnapshots);
    FileSnapshot newFileSnapshot = newFileSnapshots.get(0);

    PatchEmojiPackImageCommand patchEmojiPackImageCommand = PatchEmojiPackImageCommand.of(
        request.getEmojiId(),
        request.getSub(),
        before.getName(),
        before.getDescription(),
        request.getImageId(),
        toPatchEmojiImageCommandsForPatchImage(before, request, newFileSnapshot, targetImageRef),
        before.getVer());

    EmojiImageRef patchedEmojiImageRef;
    try {
      // 5) 이모지 이미지 수정 요청
      patchedEmojiImageRef = emojiCommandService.patchImage(patchEmojiPackImageCommand);
    } catch (RuntimeException re) {
      // 6) 이모지 수정 실패 시, 신규 파일 정리
      cleanupEmojiFilesQuietly(userFileIdentitySnapshot.getSub(), List.of(newFileSnapshot.getKey()));
      throw re;
    }

    // 7) 이모지 수정 성공 시, 교체된 기존 파일 정리
    cleanupEmojiFilesQuietly(userFileIdentitySnapshot.getSub(), List.of(targetImageRef.getFileKey()));

    // 8) 성공 시, 이모지 이미지 수정 응답 반환
    return PatchEmojiImageResponse.from(patchedEmojiImageRef);
  }

  private CreateEmojiFileCommand toCreateEmojiFileCommand(
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      List<CreateEmojiImageRequest> requestEmojiImageList) {

    List<CreateEmojiFileItemCommand> fileItemCommands = new ArrayList<>();
    for (CreateEmojiImageRequest emojiImageRequest : requestEmojiImageList) {
      fileItemCommands.add(CreateEmojiFileItemCommand.of(
          emojiImageRequest.getSize(),
          emojiImageRequest.getMimeType(),
          emojiImageRequest.getFileKey(),
          emojiImageRequest.getOriginalFilename()));
    }

    return CreateEmojiFileCommand.of(
        userFileIdentitySnapshot.getSub(),
        userFileIdentitySnapshot.getPubId(),
        userFileIdentitySnapshot.getNickname(),
        fileItemCommands);
  }

  private CreateEmojiFileCommand toCreateEmojiFileCommandForPatchImage(
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      PatchEmojiImageFileRequest request) {
    return CreateEmojiFileCommand.of(
        userFileIdentitySnapshot.getSub(),
        userFileIdentitySnapshot.getPubId(),
        userFileIdentitySnapshot.getNickname(),
        List.of(
            CreateEmojiFileItemCommand.of(
                request.getSize(),
                request.getMimeType(),
                request.getFileKey(),
                request.getOriginalFilename())));
  }

  private List<PatchEmojiImageCommand> toPatchEmojiImageCommandsForPatchImage(
      EmojiPack before,
      PatchEmojiImageFileRequest request,
      FileSnapshot newFileSnapshot,
      EmojiImageRef targetImageRef) {
    return before.getEmojiImageRefs().stream()
        .map(imageRef -> {
          if (targetImageRef.getId().equals(imageRef.getId())) {
            return PatchEmojiImageCommand.of(
                imageRef.getId(),
                newFileSnapshot.getId(),
                newFileSnapshot.getKey(),
                request.getOriginalFilename(),
                newFileSnapshot.getContentType(),
                newFileSnapshot.getSize(),
                request.getIsPrimary());
          }

          PatchEmojiImageCommand existing = toPatchEmojiImageCommand(imageRef);
          if (!Boolean.TRUE.equals(request.getIsPrimary())) return existing;

          return PatchEmojiImageCommand.of(
              existing.getId(),
              existing.getFileId(),
              existing.getFileKey(),
              existing.getOriginalFilename(),
              existing.getContentType(),
              existing.getSize(),
              false);
        })
        .toList();
  }

  private EmojiImageRef findTargetImageRef(EmojiPack emojiPack, String imageId) {
    return emojiPack.getEmojiImageRefs().stream()
        .filter(imageRef -> imageId.equals(imageRef.getId()))
        .findFirst()
        .orElseThrow(() -> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND_IMAGE_REF));
  }

  private PatchImagePlan buildPatchImagePlan(
      EmojiPack before,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      List<PatchEmojiImageRequest> imageRequests) {
    if (imageRequests == null || imageRequests.isEmpty()) {
      List<PatchEmojiImageCommand> commands = before.getEmojiImageRefs().stream()
          .map(this::toPatchEmojiImageCommand)
          .toList();
      validatePrimaryImage(commands);
      return new PatchImagePlan(commands, List.of(), List.of());
    }

    List<FileSnapshot> fileSnapshots = fileOutboundPort.createEmojiImageFiles(
        toCreateEmojiFileCommandForPatch(userFileIdentitySnapshot, imageRequests));
    if (fileSnapshots == null || fileSnapshots.size() != imageRequests.size()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "created file snapshots must match requested emoji images");
    }

    boolean partialPatch = imageRequests.stream()
        .allMatch(imageRequest -> imageRequest.getId() != null && !imageRequest.getId().isBlank());
    List<PatchEmojiImageCommand> commands = partialPatch
        ? mergePartialPatchImages(before, imageRequests, fileSnapshots)
        : toPatchEmojiImageCommands(fileSnapshots, imageRequests);
    validatePrimaryImage(commands);

    List<String> newFileKeys = fileSnapshots.stream()
        .map(FileSnapshot::getKey)
        .toList();
    List<String> oldFileKeys = partialPatch
        ? before.getEmojiImageRefs().stream()
            .filter(imageRef -> imageRequests.stream()
                .anyMatch(request -> request.getId().equals(imageRef.getId())))
            .map(EmojiImageRef::getFileKey)
            .toList()
        : before.getEmojiImageRefs().stream()
            .map(EmojiImageRef::getFileKey)
            .toList();

    return new PatchImagePlan(commands, newFileKeys, oldFileKeys);
  }

  private CreateEmojiFileCommand toCreateEmojiFileCommandForPatch(
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      List<PatchEmojiImageRequest> requestEmojiImageList) {
    List<CreateEmojiFileItemCommand> fileItemCommands = new ArrayList<>();
    for (PatchEmojiImageRequest emojiImageRequest : requestEmojiImageList) {
      fileItemCommands.add(CreateEmojiFileItemCommand.of(
          emojiImageRequest.getSize(),
          emojiImageRequest.getMimeType(),
          emojiImageRequest.getFileKey(),
          emojiImageRequest.getOriginalFilename()));
    }

    return CreateEmojiFileCommand.of(
        userFileIdentitySnapshot.getSub(),
        userFileIdentitySnapshot.getPubId(),
        userFileIdentitySnapshot.getNickname(),
        fileItemCommands);
  }

  private List<PatchEmojiImageCommand> mergePartialPatchImages(
      EmojiPack before,
      List<PatchEmojiImageRequest> imageRequests,
      List<FileSnapshot> fileSnapshots) {
    Map<String, PatchEmojiImageCommand> replacementById = new HashMap<>();
    boolean hasNewPrimary = imageRequests.stream()
        .anyMatch(imageRequest -> Boolean.TRUE.equals(imageRequest.getIsPrimary()));

    for (int i = 0; i < imageRequests.size(); i++) {
      PatchEmojiImageRequest imageRequest = imageRequests.get(i);
      FileSnapshot fileSnapshot = fileSnapshots.get(i);
      replacementById.put(
          imageRequest.getId(),
          PatchEmojiImageCommand.of(
              fileSnapshot.getId(),
              fileSnapshot.getId(),
              fileSnapshot.getKey(),
              imageRequest.getOriginalFilename(),
              fileSnapshot.getContentType(),
              fileSnapshot.getSize(),
              imageRequest.getIsPrimary()));
    }

    return before.getEmojiImageRefs().stream()
        .map(imageRef -> {
          PatchEmojiImageCommand replacement = replacementById.get(imageRef.getId());
          if (replacement != null) return replacement;

          PatchEmojiImageCommand existing = toPatchEmojiImageCommand(imageRef);
          if (!hasNewPrimary) return existing;

          return PatchEmojiImageCommand.of(
              existing.getId(),
              existing.getFileId(),
              existing.getFileKey(),
              existing.getOriginalFilename(),
              existing.getContentType(),
              existing.getSize(),
              false);
        })
        .toList();
  }

  private PatchEmojiImageCommand toPatchEmojiImageCommand(EmojiImageRef imageRef) {
    return PatchEmojiImageCommand.of(
        imageRef.getId(),
        imageRef.getFileId(),
        imageRef.getFileKey(),
        imageRef.getOriginalFilename(),
        imageRef.getMimeType(),
        imageRef.getSize(),
        imageRef.isPrimary());
  }

  private void validatePrimaryImage(List<PatchEmojiImageCommand> commands) {
    long primaryCount = commands.stream()
        .filter(command -> Boolean.TRUE.equals(command.getIsPrimary()))
        .count();
    if (primaryCount != 1L) {
      throw new EmojiCustomException(EmojiExceptionCode.PRIMARY_IMAGE_MUST_BE_ONE);
    }
  }

  private void cleanupEmojiFilesQuietly(String userSub, List<String> fileKeys) {
    if (fileKeys == null || fileKeys.isEmpty()) return;

    try {
      fileOutboundPort.deleteEmojiImageFiles(DeleteEmojiFileCommand.of(userSub, fileKeys));
    } catch (Exception e) {
      log.warn("Failed to cleanup emoji files. userSub={}, keys={}", userSub, fileKeys, e);
    }
  }

  private List<CreateEmojiImageCommand> toCreateEmojiImageCommands(
      List<FileSnapshot> fileSnapshotList,
      List<CreateEmojiImageRequest> requestEmojiImageList) {

    List<CreateEmojiImageCommand> commands = new ArrayList<>();
    for (int i = 0; i < fileSnapshotList.size(); i++) {
      FileSnapshot fileSnapshot = fileSnapshotList.get(i);
      CreateEmojiImageRequest imageRequest = requestEmojiImageList.get(i);

      commands.add(CreateEmojiImageCommand.of(
          fileSnapshot.getId(),
          fileSnapshot.getKey(),
          imageRequest.getOriginalFilename(),
          fileSnapshot.getContentType(),
          fileSnapshot.getSize(),
          imageRequest.getIsPrimary()));
    }
    return commands;
  }

  private List<PatchEmojiImageCommand> toPatchEmojiImageCommands(
      List<FileSnapshot> fileSnapshotList,
      List<PatchEmojiImageRequest> requestEmojiImageList) {

    if (fileSnapshotList == null || fileSnapshotList.size() != requestEmojiImageList.size()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "patched file snapshots must match requested emoji images");
    }

    List<PatchEmojiImageCommand> commands = new ArrayList<>();
    for (int i = 0; i < fileSnapshotList.size(); i++) {
      FileSnapshot fileSnapshot = fileSnapshotList.get(i);
      PatchEmojiImageRequest imageRequest = requestEmojiImageList.get(i);

      commands.add(PatchEmojiImageCommand.of(
          null,
          fileSnapshot.getId(),
          fileSnapshot.getKey(),
          imageRequest.getOriginalFilename(),
          fileSnapshot.getContentType(),
          fileSnapshot.getSize(),
          imageRequest.getIsPrimary()));
    }
    return commands;
  }

  private void sendApproveEmojiPackNotification(EmojiPack emojiPack) {
    if (emojiPack.getOwnerSub() == null || emojiPack.getOwnerSub().isBlank()) return;

    UserIdentitySnapshot userIdentitySnapshot = userQueryOutboundPort.getAdmin();

    try {
      notificationCommandOutboundPort.sendEmojiPack(
          SendEmojiPackCommand.of(
              emojiPack.getOwnerSub(), userIdentitySnapshot.getSub(), emojiPack.getId(),
              emojiPack.getName(), emojiPack.getStatus().getCode(),
              resolveApproveEmojiPackNotificationTitle(emojiPack),
              resolveApproveEmojiPackNotificationMessage(emojiPack),
              buildApproveEmojiPackPayloadJson(emojiPack)));
    } catch (Exception e) {
      log.warn(
          "Failed to send emoji pack review notification. emojiPackId={}",
          emojiPack.getId(), e);
    }
  }

  private static String resolveEventType(String status) {
    if ("ACTIVE".equals(status)) {
      return NotificationConstants.EVENT_TYPE_EMOJI_PACK_APPROVED;
    }
    return NotificationConstants.EVENT_TYPE_EMOJI_PACK_REJECTED;
  }

  private static String resolveApproveEmojiPackNotificationTitle(EmojiPack emojiPack) {
    return emojiPack.getStatus().equals(EmojiPackStatus.ACTIVE)
        ? "이모지 생성 승인"
        : "이모지 생성 거절";
  }

  private static String resolveApproveEmojiPackNotificationMessage(EmojiPack emojiPack) {
    String name = emojiPack.getName() == null
        ? "" : "\"" + emojiPack.getName() + "\" ";
    return emojiPack.getStatus().equals(EmojiPackStatus.ACTIVE)
        ? name + "이모지 생성을 승인하였습니다."
        : name + "이모지 생성을 거절하였습니다.";
  }

  private String buildApproveEmojiPackPayloadJson(EmojiPack emojiPack) {
    return "{\"emojiPackId\":\"" + emojiPack.getId()
        + "\",\"status\":\"" + emojiPack.getStatus().getCode()
        + "\"}";
  }

  private record PatchImagePlan(
      List<PatchEmojiImageCommand> emojiImageCommands,
      List<String> newFileKeys,
      List<String> oldFileKeys
  ) {
  }
}
