package com.memecommerce.file.infra.create.service;

import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.infra.create.repository.FileCommandRepositoryV1;
import com.memecommerce.file.port.create.service.FileCommandServiceV1;
import com.memecommerce.file.port.create.usecase.command.CreateFileCommand;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileCommandServiceImplV1 implements FileCommandServiceV1 {
  private final Clock clock;
  private final FileCommandRepositoryV1 repository;
  private final String privateBucket;
  private final String publicBucket;

  @Override
  public String create(CreateFileCommand command) {
    Instant now = Instant.now(clock);
    FileType fileType = FileType.from(command.getType());
    String fileId = buildFileId(fileType, now, UUID.randomUUID());
    KeyStrategy strategy = KeyStrategy.defaultFor(fileType, command.getProductName());

    UploadFile file =
        UploadFile.builder()
            .userSub(command.getSub())
            .fileId(fileId)
            .pubId(command.getPubId())
            .fileType(fileType)
            .bucket(strategy.isPublic() ? publicBucket : privateBucket)
            .key(command.getKey())
            .contentType(command.getMimeType())
            .size(command.getSize())
            .createdAt(now)
            .build();

    repository.create(file, command.getOriginalFilename());
    return fileId;
  }

  private static String buildFileId(FileType type, Instant ts, UUID uuid) {
    return type.value() + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}
