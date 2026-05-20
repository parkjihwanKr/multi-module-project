package com.memecommerce.file.infra.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.support.FileAssert;
import com.memecommerce.file.port.repository.FileQueryRepositoryV1;
import com.memecommerce.file.port.repository.FileTxnRepositoryV1;
import com.memecommerce.file.port.usecase.command.user.ReplaceRoleProofFilesCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RoleProofFileService {

  private final Clock clock;
  private final FileFactory fileFactory;
  private final FileQueryRepositoryV1 fileQueryRepository;
  private final FileTxnRepositoryV1 fileTxnRepository;
  private final ObjectStoragePort objectStorage;
  private final String privateBucket;

  public List<FileSnapshot> replaceRoleProofFiles(
      ReplaceRoleProofFilesCommand command) {
    // 1) 필드 상수화
    final String sub = command.getSub();
    final String pubId = command.getPubId();
    final List<S3ObjectMeta> objectMetas = command.getS3ObjectMetas();
    final String ownerNickname = command.getOwnerNickname();

    // 2) 신규 key 정규화
    List<String> newKeys = objectMetas.stream()
        .filter(meta -> meta != null && meta.getKey() != null && !meta.getKey().isBlank())
        .map(S3ObjectMeta::getKey)
        .distinct()
        .toList();

    FileAssert.require(!newKeys.isEmpty(), "role-doc fileKeys가 비어있습니다.");

    // 3) prefix 검증
    KeyStrategy keyStrategy = KeyStrategy.defaultFor(FileType.ROLE_DOC, null);
    String requiredPrefix = keyStrategy.prefixFor(pubId);

    for (String key : newKeys) {
      FileAssert.require(
          key.startsWith(requiredPrefix),
          "role-doc key prefix가 올바르지 않습니다. requiredPrefix="
              + requiredPrefix
              + ", key="
              + key);
    }

    // 4) 기존 메타 조회
    List<UploadFile> oldFileList = fileQueryRepository.listByUserAndType(command.getSub(), FileConstant.ROLE_DOC);

    List<String> oldKeys = oldFileList == null ? List.of()
        : oldFileList.stream()
            .map(UploadFile::getKey)
            .filter(key -> key != null && !key.isBlank())
            .distinct()
            .toList();

    List<String> oldIds = oldFileList == null ? List.of()
        : oldFileList.stream()
            .map(UploadFile::getFileId)
            .filter(fileId -> fileId != null && !fileId.isBlank())
            .distinct()
            .toList();

    // 5) 신규 메타 생성
    Instant now = Instant.now(clock);
    List<UploadFile> newItems = new ArrayList<>(newKeys.size());

    for (String key : newKeys) {
      String fileId = buildFileId(FileConstant.ROLE_DOC, now, UUID.randomUUID());
      newItems.add(fileFactory.fromRoleProof(sub, pubId, key, ownerNickname, now));
    }

    // 6) 신규 저장
    try {
      fileTxnRepository.putAll(newItems);
    } catch (Exception e) {
      try {
        objectStorage.deleteAllBatch(privateBucket, newKeys);
      } catch (Exception ignore) {}
      throw e;
    }

    // 7) 기존 파일 삭제
    if (!oldKeys.isEmpty()) objectStorage.deleteAll(privateBucket, oldKeys);

    // 8) 기존 메타 삭제
    if (!oldIds.isEmpty()) fileTxnRepository.deleteAll(sub, oldIds);

    // 9) 스냅샷 반환
    return FileSnapshot.ofList(newItems);
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}
