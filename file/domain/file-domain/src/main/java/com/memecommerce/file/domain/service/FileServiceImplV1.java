// :common:domain/file/.../FileServiceImplV1.java
package com.memecommerce.file.domain.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.common.types.FileMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.domain.converter.FileConverter;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.repository.FileRepositoryV1;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileServiceImplV1 implements FileServiceV1 {

  private final FileRepositoryV1 fileRepository;
  private final ObjectStoragePort objectStorage;
  private final String bucket;

  @Override
  public void replaceRoleProof(String sub, List<String> fileKeyList, String ownerNickname) {
    if (sub == null || sub.isBlank())
      throw new IllegalArgumentException("sub is required");
    if (fileKeyList == null || fileKeyList.isEmpty())
      throw new IllegalArgumentException("1~3 fileKeys required");
    if (fileKeyList.size() > 3)
      throw new IllegalArgumentException("fileKey is greater than 3");

    var cleaned
        = fileKeyList.stream().filter(k -> k != null && !k.isBlank())
        .map(String::trim).distinct().toList();
    if (cleaned.isEmpty())
      throw new IllegalArgumentException("empty fileKeys");

    List<UploadFile> oldFileList = fileRepository.listByUserAndType(sub, "role-doc");
    List<String> oldKeys = oldFileList.stream()
        .map(UploadFile::getKey)
        .filter(k -> k != null && !k.isBlank())
        .toList();
    List<String> oldIds  = oldFileList.stream()
        .map(UploadFile::getFileId)
        .toList();

    // 2) S3 삭제 (보수적 전략: 실패 시 예외 던져 중단)
    if (!oldKeys.isEmpty()) objectStorage.deleteAll(bucket, oldKeys);

    // 3) DDB 삭제
    if (!oldIds.isEmpty()) fileRepository.deleteAll(sub, oldIds);

    // 4) 신규 메타 저장
    var now = Instant.now();
    var nowEpochMillis = now.toEpochMilli();
    List<UploadFile> newItems = new ArrayList<UploadFile>(cleaned.size());
    for (String key : cleaned) {
      String fileId = buildFileId("role-doc", now, UUID.randomUUID());
      newItems.add(
          FileConverter.toEntity(sub, fileId, key, nowEpochMillis, ownerNickname));
    }
    fileRepository.putAll(newItems);
  }

  @Override
  public List<StoredFileRef> createProductCert(
      List<FileMeta> fileMetaList, String userSub,
      String type, String ownerNickname) {
    // 1. 타입 고정/검증
    final String TYPE_CERT = "product-certificates";
    if (!TYPE_CERT.equals(type)) {
      throw new IllegalArgumentException("상품 증명(type=" + type + ")만 업로드 가능합니다.");
    }

    // 2. 입력 검증
    if (userSub == null || userSub.isBlank()) {
      throw new IllegalArgumentException("userSub is required");
    }
    if (fileMetaList == null || fileMetaList.isEmpty()) {
      throw new IllegalArgumentException("at least 1 file is required");
    }

    // 3 정규화 + 정책 검증
    final long MAX_DOC_BYTES = 10L * 1024 * 1024; // 10MB
    var cleaned = fileMetaList.stream()
        .filter(Objects::nonNull)
        .map(m -> new FileMeta(
            m.getKey() == null ? null : m.getKey().trim(),
            m.getContentType() == null ? null : m.getContentType().trim(),
            m.getSize()))
        .filter(m -> m.getKey() != null && !m.getKey().isBlank())
        .distinct() // 같은 키/메타 중복 방지(필요 시 key만 기준으로 distinct 구현)
        .toList();

    if (cleaned.isEmpty()) {
      throw new IllegalArgumentException("empty file list");
    }

    for (var fm : cleaned) {
      if (fm.getSize() == null || fm.getSize() < 0 || fm.getSize() > MAX_DOC_BYTES) {
        throw new IllegalArgumentException("invalid certificate size: " + fm.getSize());
      }
      // 증명서는 PDF만 허용(팀 정책에 맞게 확장)
      if (fm.getContentType() == null || !fm.getContentType().equalsIgnoreCase("application/pdf")) {
        throw new IllegalArgumentException("unsupported certificate mime: " + fm.getContentType());
      }
    }

    // 4. 엔티티 변환/저장
    var now = Instant.now();
    var nowEpochMilli = now.toEpochMilli();
    List<UploadFile> uploadFileList = new ArrayList<>(cleaned.size());
    for (var fm : cleaned) {
      String fileId = buildFileId(TYPE_CERT, now, UUID.randomUUID());
      uploadFileList.add(
          FileConverter.toEntity(
              userSub, fileId, fm.getKey(), nowEpochMilli, ownerNickname,
              fm.getContentType(), fm.getSize())
      );
    }

    fileRepository.putAll(uploadFileList);
    return FileConverter.toStoredFileRefList(uploadFileList);
  }

  @Override
  public List<StoredFileRef> createProductImage(
      List<FileMeta> fileMetaList, String userSub,
      String type, String ownerNickname) {
    return null;
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    // UTC 고정폭 포맷(사전식 정렬 안전) — ISO_INSTANT 또는 epoch_ms 사용
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}
