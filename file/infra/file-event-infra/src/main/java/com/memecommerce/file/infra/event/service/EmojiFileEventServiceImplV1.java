package com.memecommerce.file.infra.event.service;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.event.repository.FileEventAdapterV1;
import com.memecommerce.file.port.event.service.EmojiFileEventServiceV1;
import com.memecommerce.file.port.event.usecase.command.CreateEmojiFileEventCommand;
import com.memecommerce.file.port.event.usecase.command.EmojiFileCleanupEventCommand;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class EmojiFileEventServiceImplV1 implements EmojiFileEventServiceV1 {
  private final FileEventAdapterV1 fileEventAdapter;
  private final String publicBucket;
  private final Clock clock;
  private final FileFactory fileFactory;

  @Override
  public EmojiFileCleanupEventCommand createWithCleanupHandle(CreateEmojiFileEventCommand command) {
    Instant now = Instant.now(clock);

    require(command != null && !command.fileRequests().isEmpty(), "이모지 파일 생성 요청은 필수입니다.");
    requireText(command.userSub(), "userSub");
    requireText(command.pubId(), "pubId");
    requireText(command.nickname(), "nickname");

    List<UploadFile> files = new ArrayList<>();
    for (CreateEmojiFileEventCommand.Item item : command.fileRequests()) {
      require(item != null && item.size() > 0, "이모지 파일 정보가 올바르지 않습니다.");
      requireText(item.mimeType(), "mimeType");
      requireText(item.fileKey(), "fileKey");
      requireText(item.originalFilename(), "originalFilename");
      String fileId =
          FileConstant.EMOJI_DRAFT_IMAGE
              + "#"
              + DateTimeFormatter.ISO_INSTANT.format(now)
              + "#"
              + UUID.randomUUID();
      files.add(
          fileFactory.fromWithPubId(
              command.userSub(),
              fileId,
              item.fileKey(),
              command.pubId(),
              publicBucket,
              command.nickname(),
              item.mimeType(),
              item.size(),
              now));
    }
    fileEventAdapter.putFiles(files);
    List<String> skList = files.stream().map(UploadFile::getFileId).toList();
    List<EmojiFileCleanupEventCommand.Snapshot> snapshots =
        files.stream()
            .map(
                file ->
                    new EmojiFileCleanupEventCommand.Snapshot(
                        file.getFileId(), file.getKey(), file.getContentType(), file.getSize()))
            .toList();
    return new EmojiFileCleanupEventCommand(
        command.userSub(),
        java.util.Collections.nCopies(skList.size(), command.userSub()),
        skList,
        snapshots);
  }

  @Override
  public void enqueueCleanup(EmojiFileCleanupEventCommand command) {
    if (command == null || command.isEmpty()) return;
    fileEventAdapter.createEmojiCleanupOutbox(
        command.userSub(), command.pkList(), command.skList(), Instant.now(clock));
  }

  private static void require(boolean condition, String message) {
    if (!condition) throw FileCustomException.invalidArgument(message);
  }

  private static void requireText(String value, String field) {
    require(value != null && !value.isBlank(), field + "은 필수입니다.");
  }
}
