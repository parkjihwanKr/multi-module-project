package com.memecommerce.common.api.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.memecommerce.common.api.utils.FileUtils;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class FileRequestDto {
  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PresignDto {
    private String type;      // role-doc | post-asset | profile-image ...
    private String filename;  // 원본 파일명
    @JsonAlias({"contentType", "mimeType"})
    private String mimeType;  // image/png | application/pdf ...
    private long size;
  }

  public String safeExtension(String filename) {
    return FileUtils.extOf(filename);
  }

  public boolean isImage(String mimeType) {
    return mimeType != null && mimeType.toLowerCase().startsWith("image/");
  }

  public boolean isPdf(String mimeType) {
    return "application/pdf".equalsIgnoreCase(mimeType);
  }
}
