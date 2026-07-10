package com.memecommerce.file.api.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RegisterUploadedFilesResponseDto {

  private final List<String> fileIds;

  public static RegisterUploadedFilesResponseDto of(List<String> fileIds) {
    return RegisterUploadedFilesResponseDto.builder()
        .fileIds(fileIds == null ? List.of() : List.copyOf(fileIds))
        .build();
  }
}
