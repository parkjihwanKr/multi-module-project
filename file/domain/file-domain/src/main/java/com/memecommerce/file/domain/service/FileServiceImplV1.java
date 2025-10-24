// :common:domain/file/.../FileServiceImplV1.java
package com.memecommerce.file.domain.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.file.domain.converter.FileConverter;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.repository.FileRepositoryV1;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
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

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    // UTC 고정폭 포맷(사전식 정렬 안전) — ISO_INSTANT 또는 epoch_ms 사용
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}
