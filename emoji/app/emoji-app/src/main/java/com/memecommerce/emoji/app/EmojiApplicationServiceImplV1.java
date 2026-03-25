package com.memecommerce.emoji.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.domain.entity.EmojiStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiCommandServiceV1;
import com.memecommerce.emoji.port.service.EmojiQueryServiceV1;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiCommand;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.query.GetSummarizedEmojiQuery;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiRequest;
import com.memecommerce.emoji.port.usecase.request.GetSummarizedEmojiPageRequest;
import com.memecommerce.emoji.port.usecase.response.CreateEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.GetEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.GetSummarizedEmojiResponse;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.CreateEmojiFileCommand;
import com.memecommerce.file.port.usecase.command.CreateEmojiFileItemCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserFileIdentitySnapshot;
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
  public CreateEmojiResponse create(CreateEmojiRequest request) {
    // 1) 파일 저장에 필요한 사용자 스냅샷 조회
    UserFileIdentitySnapshot userFileIdentitySnapshot =
        userQueryOutboundPort.getUserFileIdentitySnapshot(request.getSub());

    // 2) 공통 사용자 정보 + 개별 파일 목록으로 파일 생성 요청을 구성
    CreateEmojiFileCommand createEmojiFileCommand =
        toCreateEmojiFileCommand(userFileIdentitySnapshot, request.getEmojiImageRequests());

    // 3) 실제 저장된 파일 결과를 먼저 확보
    List<FileSnapshot> fileSnapshotList =
        fileOutboundPort.createEmotionImage(createEmojiFileCommand);

    // 4) 저장 결과(FileSnapshot) 기준으로 이모지 이미지 커맨드를 구성
    List<CreateEmojiImageCommand> emojiImageCommands =
        toCreateEmojiImageCommands(fileSnapshotList, request.getEmojiImageRequests());

    // 5) 이모지를 생성
    CreateEmojiCommand emojiCommand = CreateEmojiCommand.of(
        request.getName(), request.getDescription(),
        request.getSub(), emojiImageCommands);

    Emoji emoji = emojiCommandService.create(emojiCommand);

    // 6) 생성 결과를 응답으로 변환
    return CreateEmojiResponse.from(emoji);
  }

  @Override
  public GetEmojiResponse get(String id) {
    // 1) 이모지 조회
    Emoji emoji = emojiQueryService.get(id);

    // 2) 이모지 상태 및 삭제되었는지 확인
    if (emoji.getStatus().equals(EmojiStatus.PENDING))
      throw new EmojiCustomException(EmojiExceptionCode.PENDING_STATUS);
    if (emoji.getIsDeleted())
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);

    // 3) 반환
    return GetEmojiResponse.from(emoji);
  }

  @Override
  public PageResult<GetSummarizedEmojiResponse> summarized(
      GetSummarizedEmojiPageRequest request) {
    // 1) 요약된 이모지 리스트 조회
    GetSummarizedEmojiQuery query = GetSummarizedEmojiQuery.from(request);
    PageResult<GetSummarizedEmojiResult> summarizedEmojiResult = emojiQueryService.summarized(query);

    // 2) Result -> Response 변환
    //  이미 Result 값에서 모든 값을 변환해서 오지만, 규칙에 의하여 Response로 변환
    List<GetSummarizedEmojiResponse> summarizedEmojiResponses =
        summarizedEmojiResult.getItems().stream()
            .map(GetSummarizedEmojiResponse::from)
            .toList();

    // 3) 페이지 반환
    return PageResult.of(summarizedEmojiResponses, request.getPageRequest().getCursor());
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
}