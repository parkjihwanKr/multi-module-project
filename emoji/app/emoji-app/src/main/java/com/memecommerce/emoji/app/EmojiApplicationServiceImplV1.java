package com.memecommerce.emoji.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiCommandServiceV1;
import com.memecommerce.emoji.port.service.EmojiQueryServiceV1;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.query.GetSummarizedEmojiQuery;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.GetSummarizedEmojiPackPageRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiRequest;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.response.CreateEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.GetEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.GetSummarizedEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.ApproveEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.SoftDeleteEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.emoji.CreateEmojiFileCommand;
import com.memecommerce.file.port.usecase.command.emoji.CreateEmojiFileItemCommand;
import com.memecommerce.file.port.usecase.command.emoji.PatchEmojiFileCommand;
import com.memecommerce.file.port.usecase.command.emoji.PatchEmojiFileItemCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserFileIdentitySnapshot;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiApplicationServiceImplV1 implements EmojiApplicationServiceV1 {

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final EmojiQueryServiceV1 emojiQueryService;
  private final EmojiCommandServiceV1 emojiCommandService;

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
  public GetEmojiPackResponse get(String id) {
    // 1) 이모지 조회
    EmojiPack emojiPack = emojiQueryService.get(id);

    // 2) 이모지 상태 및 삭제되었는지 확인
    if (emojiPack.getStatus().equals(EmojiStatus.PENDING))
      throw new EmojiCustomException(EmojiExceptionCode.PENDING_STATUS);
    if (emojiPack.getIsDeleted())
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);

    // 3) 반환
    return GetEmojiPackResponse.from(emojiPack);
  }

  @Override
  public PageResult<GetSummarizedEmojiPackResponse> summarized(
      GetSummarizedEmojiPackPageRequest request) {
    // 1) 요약된 이모지 리스트 조회
    GetSummarizedEmojiQuery query = GetSummarizedEmojiQuery.from(request);
    PageResult<GetSummarizedEmojiResult> summarizedEmojiResult = emojiQueryService.summarized(query);

    // 2) Result -> Response 변환
    List<GetSummarizedEmojiPackResponse> summarizedEmojiResponses =
        summarizedEmojiResult.getItems().stream()
            .map(GetSummarizedEmojiPackResponse::from)
            .toList();

    // 3) 페이지 반환
    return PageResult.of(summarizedEmojiResponses, request.getPageRequest().getCursor());
  }

  @Override
  public PatchEmojiResponse patch(PatchEmojiRequest request) {
    // 1) 수정 대상 이모지 조회
    EmojiPack before = emojiQueryService.get(request.getEmojiId());

    // 2) 수정 가능한 상태인지 확인 - PENDING || ACTIVE 상태도 수정 가능
    // - 대신 ACTIVE 상태에서 다시 'PENDING'으로 변경
    if (before.getIsDeleted())
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);

    // 3) 파일 저장에 필요한 사용자 스냅샷 조회
    UserFileIdentitySnapshot userFileIdentitySnapshot =
        userQueryOutboundPort.getUserFileIdentitySnapshot(request.getSub());

    // 4) 기존 파일 삭제 후 재생성 요청 구성
    PatchEmojiFileCommand patchEmojiFileCommand =
        toPatchEmojiFileCommand(
            userFileIdentitySnapshot,
            before,
            request.getEmojiImageRequests());

    // 5) 실제 파일 교체 결과 확보
    List<FileSnapshot> fileSnapshotList =
        fileOutboundPort.replaceEmojiImageFiles(patchEmojiFileCommand);

    // 6) 저장 결과(FileSnapshot) 기준으로 이모지 이미지 수정 커맨드 구성
    List<PatchEmojiImageCommand> emojiImageCommands =
        toPatchEmojiImageCommands(fileSnapshotList, request.getEmojiImageRequests());

    // 7) 이모지 수정
    PatchEmojiPackCommand command = PatchEmojiPackCommand.of(
        request.getEmojiId(),
        request.getSub(),
        request.getName(),
        request.getDescription(),
        emojiImageCommands);

    EmojiPack patchedEmojiPack = emojiCommandService.patch(command);

    // 8) 응답 반환
    return PatchEmojiResponse.from(patchedEmojiPack);
  }

  @Override
  public ApproveEmojiPackResponse approve(ApproveEmojiPackRequest request) {
    // 1) 사용자 관리자 검증
    UserIdentitySnapshot identitySnapshot
        = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    if(!identitySnapshot.getRole().equals("ROLE_ADMIN"))
      throw new EmojiCustomException(EmojiExceptionCode.UNAUTHORIZED);

    // 2) 이모지 조회
    EmojiPack update = emojiQueryService.get(request.getId());

    // 3) 이모지 검증
    //  - 이미 삭제되어있으면 안됨
    //  - 이미 활성화 단계면 안 됨. -> PENDING, ACTIVE 두 상태만 존재
    if (update.getIsDeleted())
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);
    if (update.getStatus().equals(EmojiStatus.ACTIVE))
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_ACTIVE_STATUS);

    // 4) 이모지 수정
    EmojiPack emojiPack = emojiCommandService.approve(update.getId());

    // 5) 응답 반환
    return ApproveEmojiPackResponse.from(emojiPack);
  }

  @Override
  public SoftDeleteEmojiPackResponse softDelete(SoftDeleteEmojiPackRequest request) {
    // 1) 이모지 조회
    EmojiPack before = emojiQueryService.get(request.getId());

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

  private PatchEmojiFileCommand toPatchEmojiFileCommand(
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      EmojiPack emojiPack,
      List<PatchEmojiImageRequest> requestEmojiImageList) {

    List<String> deleteFileKeys = emojiPack.getEmojiImageRefs().stream()
        .map(EmojiImageRef::getFileKey)
        .toList();

    List<PatchEmojiFileItemCommand> fileItemCommands = new ArrayList<>();
    for (PatchEmojiImageRequest emojiImageRequest : requestEmojiImageList) {
      fileItemCommands.add(PatchEmojiFileItemCommand.of(
          emojiImageRequest.getSize(),
          emojiImageRequest.getMimeType(),
          emojiImageRequest.getFileKey(),
          emojiImageRequest.getOriginalFilename()));
    }

    return PatchEmojiFileCommand.of(
        userFileIdentitySnapshot.getSub(),
        userFileIdentitySnapshot.getPubId(),
        userFileIdentitySnapshot.getNickname(),
        deleteFileKeys,
        fileItemCommands);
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

    List<PatchEmojiImageCommand> commands = new ArrayList<>();
    for (int i = 0; i < fileSnapshotList.size(); i++) {
      FileSnapshot fileSnapshot = fileSnapshotList.get(i);
      PatchEmojiImageRequest imageRequest = requestEmojiImageList.get(i);

      commands.add(PatchEmojiImageCommand.of(
          fileSnapshot.getId(),
          fileSnapshot.getKey(),
          imageRequest.getOriginalFilename(),
          fileSnapshot.getContentType(),
          fileSnapshot.getSize(),
          imageRequest.getIsPrimary()));
    }
    return commands;
  }
}