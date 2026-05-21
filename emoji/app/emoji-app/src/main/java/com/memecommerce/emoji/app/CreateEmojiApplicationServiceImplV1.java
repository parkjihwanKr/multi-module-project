package com.memecommerce.emoji.app;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.app.CreateEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiCommandServiceV1;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.response.CreateEmojiPackResponse;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.emoji.CreateEmojiFileCommand;
import com.memecommerce.file.port.usecase.command.emoji.CreateEmojiFileItemCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserFileIdentitySnapshot;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateEmojiApplicationServiceImplV1 implements CreateEmojiApplicationServiceV1 {

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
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
