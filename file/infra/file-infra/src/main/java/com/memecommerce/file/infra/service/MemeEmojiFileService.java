package com.memecommerce.file.infra.service;

import com.memecommerce.common.utils.FileExts;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.support.FileAssert;
import com.memecommerce.file.port.repository.FileRepositoryV1;
import com.memecommerce.file.port.usecase.command.memeemoji.CreateMemeEmojiImageCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiFileService {

  private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;

  private final Clock clock;
  private final FileFactory fileFactory;
  private final FileRepositoryV1 fileRepository;
  private final String publicBucket;

  public List<FileSnapshot> createMemeEmojiImageFiles(CreateMemeEmojiImageCommand command) {
    // 1) 파일 생성에 필요한 기본 파라미터 검증
    FileAssert.requireNonNull("command", command);
    FileAssert.requireNonBlank("userSub", command.getUserSub());
    FileAssert.requireNonBlank("memeEmojiId", command.getMemeEmojiId());
    FileAssert.requireNonNull("fileRequests", command.getFileRequests());
    FileAssert.require(!command.getFileRequests().isEmpty(), "파일 리스트가 비어 있습니다.");

    // 2) 중복/공백 파일 요청 정리
    List<CreateMemeEmojiImageCommand.FileItem> cleaned = deduplicate(command.getFileRequests());
    FileAssert.require(!cleaned.isEmpty(), "파일 리스트가 비어 있습니다.");

    // 3) meme-emoji 이미지 정책 검증
    validateMemeEmojiImagePolicy(command.getMemeEmojiId(), cleaned);

    // 4) 업로드 파일 메타 생성
    Instant now = Instant.now(clock);
    List<UploadFile> uploadFiles = new ArrayList<>(cleaned.size());

    for (CreateMemeEmojiImageCommand.FileItem fileRequest : cleaned) {
      String fileId = buildFileId(FileConstant.MEME_EMOJI_IMAGE, now, UUID.randomUUID());
      uploadFiles.add(
          fileFactory.from(
              command.getUserSub(),
              fileId,
              fileRequest.getFileKey(),
              publicBucket,
              command.getUserSub(),
              fileRequest.getMimeType(),
              fileRequest.getSize(),
              now));
    }

    // 5) 파일 메타 저장 및 snapshot 반환
    fileRepository.putAll(uploadFiles);
    return FileSnapshot.ofList(uploadFiles);
  }

  private static List<CreateMemeEmojiImageCommand.FileItem> deduplicate(
      List<CreateMemeEmojiImageCommand.FileItem> fileRequests) {
    // 1) fileKey 기준으로 유효한 요청만 남기고 중복 제거
    Map<String, CreateMemeEmojiImageCommand.FileItem> deduplicated = new LinkedHashMap<>();

    for (CreateMemeEmojiImageCommand.FileItem fileRequest : fileRequests) {
      if (fileRequest == null) {
        continue;
      }

      String normalizedFileKey = trimToNull(fileRequest.getFileKey());
      if (normalizedFileKey == null) {
        continue;
      }

      deduplicated.putIfAbsent(
          normalizedFileKey,
          CreateMemeEmojiImageCommand.FileItem.of(
              fileRequest.getSize(),
              trimToNull(fileRequest.getMimeType()),
              normalizedFileKey,
              trimToNull(fileRequest.getOriginalFilename()),
              fileRequest.getIsPrimary()));
    }

    // 2) 정리된 리스트 반환
    return deduplicated.values().stream().toList();
  }

  private static void validateMemeEmojiImagePolicy(
      String memeEmojiId,
      List<CreateMemeEmojiImageCommand.FileItem> fileRequests) {
    // 1) 생성 대상 memeEmoji id 기준 prefix 계산
    KeyStrategy keyStrategy = new KeyStrategy.MemeEmojiImageKeyStrategy();
    String requiredPrefix = keyStrategy.prefixFor(memeEmojiId);

    // 2) 각 파일의 size, mimeType, key prefix 검증
    for (CreateMemeEmojiImageCommand.FileItem fileRequest : fileRequests) {
      FileAssert.require(
          fileRequest.getSize() > 0 && fileRequest.getSize() <= MAX_IMAGE_BYTES,
          "파일 크기는 0보다 커야 하며 10MB 이하여야 합니다.");
      FileAssert.require(
          FileExts.isAllowedImageMime(fileRequest.getMimeType()),
          "지원하지 않는 이미지 MIME 타입입니다. mimeType=" + fileRequest.getMimeType());
      FileAssert.require(
          fileRequest.getFileKey().startsWith(requiredPrefix),
          "meme-emoji image key prefix가 올바르지 않습니다. requiredPrefix="
              + requiredPrefix
              + ", key="
              + fileRequest.getFileKey());
    }
  }

  private static String trimToNull(String value) {
    // 1) 공백 문자열을 null로 정규화
    if (value == null) {
      return null;
    }

    String trimmed = value.trim();
    return trimmed.isBlank() ? null : trimmed;
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    // 1) 파일 메타 저장용 fileId 생성
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}
