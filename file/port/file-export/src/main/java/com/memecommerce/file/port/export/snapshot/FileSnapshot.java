package com.memecommerce.file.port.export.snapshot;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;
import lombok.Builder;
import lombok.Getter;

@Getter
public class FileSnapshot {

  private final String id;
  private final String bucket;
  private final String key;
  private final String contentType;
  private final String createdAt;
  private final Long size;

  @Builder
  private FileSnapshot(
      String id, String bucket, String key, String contentType,
      Instant createdAt, Long size) {
    this.id = id;
    this.bucket = bucket;
    this.key = key;
    this.contentType = contentType;
    this.createdAt = toIsoInstantString(createdAt);
    this.size = size;
  }

  public static <T> List<FileSnapshot> ofList(
      List<T> items, Function<T, FileSnapshot> mapper) {
    if (items == null || items.isEmpty()) return List.of();

    return items.stream().map(mapper).toList();
  }

  public static FileSnapshot of(
      String id, String bucket, String key, String contentType,
      Instant createdAt, Long size) {
    return FileSnapshot.builder()
        .id(id)
        .bucket(bucket)
        .key(key)
        .contentType(contentType)
        .createdAt(createdAt)
        .size(size)
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}