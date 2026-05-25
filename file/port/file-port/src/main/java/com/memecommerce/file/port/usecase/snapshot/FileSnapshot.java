package com.memecommerce.file.port.usecase.snapshot;

import com.memecommerce.file.domain.entity.UploadFile;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class FileSnapshot {

  private final String id;
  private final String bucket;
  private final String key;
  private final String contentType;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long size;

  @Builder
  private FileSnapshot(
      String id, String bucket, String key,
      String contentType, Instant createdAt, Instant updatedAt, Long size) {
    this.id = id;
    this.bucket = bucket;
    this.key = key;
    this.contentType = contentType;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.size = size;
  }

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
        .createdAt(item.getCreatedAt())
        .updatedAt(item.getCreatedAt())
        .build();
  }

  public static FileSnapshot from(UploadFile file){
    return of(file);
  }
}
