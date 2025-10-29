package com.memecommerce.common.types;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public final class StoredFileRef{
  private String fileId;
  private String key;
  private String contentType;
  private Long size;
}