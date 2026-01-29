package com.memecommerce.file.port.usecase.snapshot;

import com.memecommerce.file.domain.entity.UploadFile;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FileSnapshot {

  private final String id;
  private final String bucket;
  private final String key;
  private final String contentType;
  private final String createdAt;
  private final Long size;

  public static List<FileSnapshot> ofList(List<UploadFile> items){
    return items.stream().map(FileSnapshot::of).toList();
  }

  public static FileSnapshot of(UploadFile item){
    return FileSnapshot.builder()
        .id(item.getFileId())
        .bucket(item.getBucket())
        .key(item.getKey())
        .contentType(item.getContentType())
        .size(item.getSize())
        .createdAt(item.getCreatedAt().toString())
        .build();
  }
}
