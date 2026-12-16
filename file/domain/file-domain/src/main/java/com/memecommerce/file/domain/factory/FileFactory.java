package com.memecommerce.file.domain.factory;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.entity.UploadFile;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

public final class FileFactory {

  public UploadFile fromRoleProof(
      String userSub, String pubId, String key, String ownerNickname, Instant now) {
    String fileId = buildFileId("role-doc", now, UUID.randomUUID());

    return UploadFile.builder()
        .userSub(userSub)
        .fileId(fileId)
        .pubId(pubId)
        .fileType(FileType.ROLE_DOC)
        .key(key)
        .createdAt(now)
        .nickname(ownerNickname)
        .build();
  }

  public UploadFile fromRoleProof(
      String userSub, String pubId, S3ObjectMeta meta, String ownerNickname, Instant now) {
    if (meta == null || meta.getKey() == null || meta.getKey().isBlank()) {
      throw new IllegalArgumentException("role proof meta 또는 key가 null 입니다.");
    }

    String fileId = buildFileId("role-doc", now, UUID.randomUUID());
    return UploadFile.builder()
        .userSub(userSub)
        .fileId(fileId)
        .pubId(pubId)
        .fileType(FileType.ROLE_DOC)
        .key(meta.getKey())
        .contentType(meta.getContentType())
        .size(meta.getSize())
        .createdAt(now)
        .nickname(ownerNickname)
        .build();
  }

  public UploadFile fromMeta(
      String userSub, String ownerNickname, String fixedType, S3ObjectMeta meta, Instant now) {
    if (meta == null || meta.getKey() == null)
      throw new IllegalArgumentException("meta 또는 key가 null 입니다.");

    String fileId = buildFileId(fixedType, now, UUID.randomUUID());

    return UploadFile.builder()
        .userSub(userSub)
        .fileId(fileId)
        .fileType(FileType.from(fixedType))
        .key(meta.getKey())
        .createdAt(now)
        .contentType(meta.getContentType())
        .size(meta.getSize())
        .nickname(ownerNickname)
        .build();
  }

  public UploadFile from(String sub, String fileId, String key, String ownerNickname, Instant now) {
    return UploadFile.builder()
        .userSub(sub)
        .fileId(fileId)
        .fileType(typeFromFileId(fileId))
        .key(key)
        .createdAt(now)
        .nickname(ownerNickname)
        .build();
  }

  public UploadFile from(
      String sub,
      String fileId,
      String key,
      String bucket,
      String ownerNickname,
      String contentType,
      Long size,
      Instant now) {
    return UploadFile.builder()
        .userSub(sub)
        .fileId(fileId)
        .fileType(typeFromFileId(fileId))
        .key(key)
        .createdAt(now)
        .nickname(ownerNickname)
        .bucket(bucket)
        .contentType(contentType)
        .size(size)
        .build();
  }

  public UploadFile fromWithPubId(
      String sub,
      String fileId,
      String key,
      String pubId,
      String bucket,
      String ownerNickname,
      String contentType,
      Long size,
      Instant now) {
    return UploadFile.builder()
        .userSub(sub)
        .fileId(fileId)
        .pubId(pubId)
        .fileType(typeFromFileId(fileId))
        .key(key)
        .createdAt(now)
        .nickname(ownerNickname)
        .bucket(bucket)
        .contentType(contentType)
        .size(size)
        .build();
  }

  public List<StoredFileRef> fromStoredFileRefList(List<UploadFile> uploadFileList) {
    return uploadFileList.stream()
        .map(
            uploadFile ->
                fromStoredFileRef(
                    uploadFile.getFileId(),
                    uploadFile.getKey(),
                    uploadFile.getContentType(),
                    uploadFile.getSize()))
        .toList();
  }

  public StoredFileRef fromStoredFileRef(String fileId, String key, String contentType, Long size) {
    return StoredFileRef.builder()
        .fileId(fileId)
        .key(key)
        .contentType(contentType)
        .size(size)
        .build();
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }

  private static FileType typeFromFileId(String fileId) {
    if (fileId == null || fileId.isBlank()) {
      return null;
    }

    int separator = fileId.indexOf('#');
    String rawType = separator < 0 ? fileId : fileId.substring(0, separator);
    try {
      return FileType.from(rawType);
    } catch (IllegalArgumentException ignored) {
      return null;
    }
  }
}
