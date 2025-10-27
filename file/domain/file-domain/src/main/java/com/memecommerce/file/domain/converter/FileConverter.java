package com.memecommerce.file.domain.converter;

import com.memecommerce.file.domain.entity.UploadFile;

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

}
