package com.memecommerce.file.domain.factory;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.domain.entity.UploadFile;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class FileFactory {

  private final Clock clock;

  public FileFactory(Clock clock) {
    this.clock = Objects.requireNonNull(clock);
  }

  public UploadFile fromRoleProof(String userSub, String key, String ownerNickname) {
    Instant now = Instant.now(clock);
    String fileId = buildFileId("role-doc", now, UUID.randomUUID());

    return UploadFile.Builder.builder()
        .userSub(userSub)
        .fileId(fileId)
        .key(key)
        .createdAt(now)
        .nickname(ownerNickname)
        .build();
  }

  public UploadFile fromMeta(
      String userSub, String ownerNickname, String fixedType, S3ObjectMeta meta) {
    if (meta == null || meta.getKey() == null)
      throw new IllegalArgumentException("meta 또는 key가 null 입니다.");

    Instant now = Instant.now(clock);
    //long nowMs = now.toEpochMilli();
    String fileId = buildFileId(fixedType, now, UUID.randomUUID());

    return UploadFile.Builder.builder()
        .userSub(userSub)
        .fileId(fileId)
        .key(meta.getKey())
        .createdAt(now)
        .contentType(meta.getContentType())
        .size(meta.getSize())
        .nickname(ownerNickname)
        .build();
  }

  public UploadFile from(
      String sub, String fileId, String key, String ownerNickname){
    Instant now = Instant.now(clock);
    return UploadFile.Builder.builder()
        .userSub(sub)
        .fileId(fileId)
        .key(key)
        .createdAt(now)
        .nickname(ownerNickname)
        .build();
  }

  public UploadFile from(
      String sub, String fileId, String key,
      String ownerNickname, String contentType, Long size){
    Instant now = Instant.now(clock);
    return UploadFile.Builder.builder()
        .userSub(sub)
        .fileId(fileId)
        .key(key)
        .createdAt(now)
        .nickname(ownerNickname)
        .contentType(contentType)
        .size(size)
        .build();
  }
  
  public List<StoredFileRef> fromStoredFileRefList(
      List<UploadFile> uploadFileList){
    return uploadFileList.stream().map(
            uploadFile ->
                fromStoredFileRef(uploadFile.getFileId(), uploadFile.getKey(),
                    uploadFile.getContentType(), uploadFile.getSize()))
        .toList();
  }

  public StoredFileRef fromStoredFileRef(
      String fileId, String key, String contentType, Long size){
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
}
