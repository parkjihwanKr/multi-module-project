package com.memecommerce.file.infra.event.service;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.event.repository.FileEventAdapterV1;
import com.memecommerce.file.port.event.service.MemeEmojiFileEventServiceV1;
import com.memecommerce.file.port.event.usecase.command.CreateMemeEmojiFileEventCommand;
import com.memecommerce.file.port.event.usecase.result.MemeEmojiFileEventSnapshot;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class MemeEmojiFileEventServiceImplV1 implements MemeEmojiFileEventServiceV1 {
  private final FileEventAdapterV1 fileEventAdapter;
  private final String publicBucket;
  private final Clock clock;
  private final FileFactory fileFactory;

  public MemeEmojiFileEventServiceImplV1(
      FileEventAdapterV1 fileEventAdapter,
      String publicBucket,
      Clock clock,
      FileFactory fileFactory) {
    this.fileEventAdapter = fileEventAdapter;
    this.publicBucket = publicBucket;
    this.clock = clock;
    this.fileFactory = fileFactory;
  }

  @Override
  public List<MemeEmojiFileEventSnapshot> createMemeEmojiImageFiles(
      CreateMemeEmojiFileEventCommand command) {
    require(command != null && !command.fileRequests().isEmpty(), "밈모지 파일 생성 요청은 필수입니다.");
    requireText(command.userSub(), "userSub");
    requireText(command.memeEmojiId(), "memeEmojiId");

    Instant now = Instant.now(clock);
    List<UploadFile> files = new ArrayList<>(command.fileRequests().size());
    for (CreateMemeEmojiFileEventCommand.Item item : command.fileRequests()) {
      require(item != null && item.size() > 0, "밈모지 파일 정보가 올바르지 않습니다.");
      requireText(item.mimeType(), "mimeType");
      requireText(item.fileKey(), "fileKey");
      requireText(item.originalFilename(), "originalFilename");
      String fileId =
          FileConstant.MEME_EMOJI_IMAGE
              + "#"
              + DateTimeFormatter.ISO_INSTANT.format(now)
              + "#"
              + UUID.randomUUID();
      files.add(
          fileFactory.from(
              command.userSub().trim(),
              fileId,
              item.fileKey(),
              publicBucket,
              command.userSub().trim(),
              item.mimeType(),
              item.size(),
              now));
    }

    fileEventAdapter.putFiles(files);

    return files.stream()
        .map(
            file ->
                new MemeEmojiFileEventSnapshot(
                    file.getFileId(),
                    file.getBucket(),
                    file.getKey(),
                    file.getContentType(),
                    file.getCreatedAt(),
                    file.getSize()))
        .toList();
  }

  private static void require(boolean condition, String message) {
    if (!condition) throw FileCustomException.invalidArgument(message);
  }

  private static void requireText(String value, String fieldName) {
    require(value != null && !value.isBlank(), fieldName + "은 필수입니다.");
  }
}
