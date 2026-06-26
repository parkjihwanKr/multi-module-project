package com.memecommerce.emoji.app;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.port.app.CreateEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiTxnServiceV1;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.constants.EmojiPackConstants;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.response.CreateEmojiPackResponse;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.file.port.export.usecase.command.emoji.CreateEmojiFileCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.CreateEmojiFileItemCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.EmojiFileCleanupCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateEmojiApplicationServiceImplV1 implements CreateEmojiApplicationServiceV1 {

  private final Clock clock;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final EmojiTxnServiceV1 emojiCommandService;
  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;

  @Override
  public CreateEmojiPackResponse create(CreateEmojiPackRequest request) {
    // 1) 파일 저장에 필요한 사용자 정보를 조회한다.
    UserFileIdentitySnapshot userFileIdentitySnapshot =
        userQueryOutboundPort.getUserFileIdentitySnapshot(request.getSub());

    // 2) 파일 생성 요청을 구성한다.
    CreateEmojiFileCommand createEmojiFileCommand =
        toCreateEmojiFileCommand(userFileIdentitySnapshot, request.getEmojiImageRequests());

    EmojiFileCleanupCommand cleanupHandle = null;
    boolean fileTaskDone = false;

    try {
      // 3) 파일을 생성하고 실패 보상용 cleanup handle을 확보한다.
      cleanupHandle =
          fileOutboundPort.createEmojiImageFilesWithCleanupHandle(createEmojiFileCommand);
      fileTaskDone = cleanupHandle != null && !cleanupHandle.isEmpty();

      List<FileSnapshot> fileSnapshotList =
          cleanupHandle == null ? List.of() : cleanupHandle.getFileSnapshots();

      // 4) 저장된 파일 기준으로 Emoji 이미지 커맨드를 구성한다.
      List<CreateEmojiImageCommand> emojiImageCommands =
          toCreateEmojiImageCommands(fileSnapshotList, request.getEmojiImageRequests());

      String emojiId = generateId();
      EmojiPackStatus status = EmojiPackStatus.REVIEW_PENDING;
      Instant now = Instant.now(clock);

      String commerceCatalogPayload =
          commerceCatalogOutboxOutboundPort.serialize(
              SerializeProductCatalogCommand.of(
                  emojiId,
                  request.getName(),
                  request.getDescription(),
                  request.getPrice().toPlainString(),
                  null,
                  null,
                  userFileIdentitySnapshot.getSub(),
                  userFileIdentitySnapshot.getNickname(),
                  resolvePrimaryImageKey(fileSnapshotList, request.getEmojiImageRequests()),
                  request.getTags().stream().map(CatalogTag::getCode).toList(),
                  request.isSearchable(),
                  EmojiPackConstants.DEFAULT_SEARCH_BOOST_SCORE,
                  status.getCode(),
                  UseCaseSupport.isoInstant(now),
                  UseCaseSupport.isoInstant(request.getSaleStartAt()),
                  UseCaseSupport.isoInstant(request.getSaleEndAt())
              ));

      // 5) EmojiPack과 Commerce Catalog Outbox를 생성한다.
      CreateEmojiPackCommand emojiCommand = CreateEmojiPackCommand.of(
          emojiId,
          request.getName(),
          request.getDescription(),
          request.getSub(),
          request.isDerivative(),
          emojiImageCommands,
          request.getTags(),
          request.getPrice(),
          request.getSaleStartAt(),
          request.getSaleEndAt(),
          request.isSearchable(),
          EmojiPackConstants.DEFAULT_SEARCH_BOOST_SCORE,
          commerceCatalogPayload);

      EmojiPack emojiPack = emojiCommandService.create(emojiCommand);

      // 6) 생성 결과를 응답으로 변환한다.
      return CreateEmojiPackResponse.from(emojiPack);
    } catch (Exception exception) {
      enqueueCleanupQuietly(cleanupHandle, fileTaskDone);
      throw exception;
    }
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

  private String resolvePrimaryImageKey(
      List<FileSnapshot> fileSnapshotList,
      List<CreateEmojiImageRequest> requestEmojiImageList
  ) {
    if (fileSnapshotList == null || fileSnapshotList.isEmpty()) {
      return null;
    }

    for (int i = 0; i < fileSnapshotList.size(); i++) {
      CreateEmojiImageRequest imageRequest = requestEmojiImageList.get(i);
      if (Boolean.TRUE.equals(imageRequest.getIsPrimary())) {
        return fileSnapshotList.get(i).getKey();
      }
    }

    return fileSnapshotList.get(0).getKey();
  }

  private void enqueueCleanupQuietly(
      EmojiFileCleanupCommand cleanupHandle,
      boolean fileTaskDone
  ) {
    if (!fileTaskDone) return;

    try {
      fileOutboundPort.enqueueEmojiFileCleanupOutbox(cleanupHandle);
    } catch (Exception ignore) {
      // CloudWatch 알람과 배치 경계에서 처리한다.
    }
  }

  private String generateId(){
    return UUID.randomUUID().toString();
  }
}
