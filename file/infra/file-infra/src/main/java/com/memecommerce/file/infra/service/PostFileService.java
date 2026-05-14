package com.memecommerce.file.infra.service;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.common.utils.FileExts;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.domain.support.FileAssert;
import com.memecommerce.file.infra.constants.PostFileConstants;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.repository.FileRepositoryV1;
import com.memecommerce.file.port.usecase.command.CreateFileCleanupOutboxCommand;
import com.memecommerce.file.port.usecase.command.EnqueueFileCleanupCommand;
import com.memecommerce.file.port.usecase.command.post.CreatePostImageFilesCommand;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostFileService {
  private final Clock clock;
  private final FileFactory fileFactory;
  private final FileRepositoryV1 fileRepository;
  private final String publicBucket;
  private final FileCleanupOutboxRepositoryV1 fileCleanupOutboxRepository;

  public List<StoredFileRef> createPostImageFiles(CreatePostImageFilesCommand command) {
    final List<S3ObjectMeta> fileMetaList = command.getFileMetaList();
    final String userSub = command.getUserSub();
    final String nickname = command.getNickname();

    FileAssert.requireNonBlank("userSub", userSub);
    FileAssert.requireNonNull("fileMetaList", fileMetaList);

    List<S3ObjectMeta> cleaned = normalizeAndFilter(fileMetaList);
    FileAssert.require(!cleaned.isEmpty(), "파일 리스트가 비어있습니다.");
    validateImagePolicy(cleaned);

    Instant now = Instant.now(clock);
    List<UploadFile> uploadFiles = new ArrayList<>(cleaned.size());
    for (S3ObjectMeta meta : cleaned) {
      uploadFiles.add(
          fileFactory.from(
              userSub,
              buildFileId(FileConstant.POST_ASSET, now, UUID.randomUUID()),
              meta.getKey(),
              publicBucket,
              nickname,
              meta.getContentType(),
              meta.getSize(),
              now));
    }

    fileRepository.putAll(uploadFiles);
    return fileFactory.fromStoredFileRefList(uploadFiles);
  }

  public void enqueuePostFileCleanupOutbox(EnqueueFileCleanupCommand command) {
    fileCleanupOutboxRepository.put(
        CreateFileCleanupOutboxCommand.of(
            command.getUserSub(),
            command.getPkList(),
            command.getSkList(),
            Instant.now(clock)));
  }

  private static List<S3ObjectMeta> normalizeAndFilter(List<S3ObjectMeta> fileMetaList) {
    return fileMetaList.stream()
        .filter(Objects::nonNull)
        .map(meta -> new S3ObjectMeta(
            trimToNull(meta.getKey()),
            trimToNull(meta.getContentType()),
            meta.getSize()))
        .filter(meta -> meta.getKey() != null && !meta.getKey().isBlank())
        .distinct()
        .toList();
  }

  private static void validateImagePolicy(List<S3ObjectMeta> metas) {
    for (S3ObjectMeta meta : metas) {
      FileAssert.require(
          meta.getSize() != null
              && meta.getSize() >= 0
              && meta.getSize() <= PostFileConstants.MAX_POST_IMAGE_BYTES,
          "invalid size: " + meta.getSize());
      FileAssert.require(
          FileExts.isAllowedImageMime(meta.getContentType()),
          "지원하지 않는 mime type : " + meta.getContentType());
    }
  }

  private static String trimToNull(String value) {
    if (value == null) return null;
    String trimmed = value.trim();
    return trimmed.isBlank() ? null : trimmed;
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}
