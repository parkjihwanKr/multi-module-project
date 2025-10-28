package com.memecommerce.file.domain.converter;

import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.domain.entity.UploadFile;
import java.util.List;

public class FileConverter {
  public static UploadFile toEntity(
      String sub, String fileId, String key,
      Long now, String ownerNickname){
    return UploadFile.builder()
        .userSub(sub)
        .fileId(fileId)
        .key(key)
        .createdAt(now)
        .nickname(ownerNickname)
        .build();
  }

  public static UploadFile toEntity(
      String sub, String fileId, String key,
      Long now, String ownerNickname, String contentType, Long size){
    return UploadFile.builder()
        .userSub(sub)
        .fileId(fileId)
        .key(key)
        .createdAt(now)
        .nickname(ownerNickname)
        .contentType(contentType)
        .size(size)
        .build();
  }

  public static List<StoredFileRef> toStoredFileRefList(
      List<UploadFile> uploadFileList){
    return uploadFileList.stream().map(
        uploadFile ->
          toStoredFileRef(uploadFile.getFileId(), uploadFile.getKey(),
              uploadFile.getContentType(), uploadFile.getSize()))
        .toList();
  }

  public static StoredFileRef toStoredFileRef(
      String fileId, String key, String contentType, Long size){
    return StoredFileRef.builder()
        .fileId(fileId)
        .key(key)
        .contentType(contentType)
        .size(size)
        .build();
  }
}
