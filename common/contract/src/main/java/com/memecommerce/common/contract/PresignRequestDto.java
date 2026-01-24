package com.memecommerce.common.contract;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PresignRequestDto {
  private String type;      // role-doc | post-asset | profile-image ...
  private String filename;  // 원본 파일명
  @JsonAlias({"contentType", "mimeType"})
  private String mimeType;  // image/png | application/pdf ...
  private long size;
}
