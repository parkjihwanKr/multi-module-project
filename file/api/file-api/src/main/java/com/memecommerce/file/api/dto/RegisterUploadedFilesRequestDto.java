package com.memecommerce.file.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

@Getter
@Jacksonized
@Builder
@AllArgsConstructor
public class RegisterUploadedFilesRequestDto {

  @Valid
  @NotNull(message = "files는 필수입니다.")
  @Size(min = 1, max = 10, message = "files는 1~10개여야 합니다.")
  private final List<FileItemDto> files;

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class FileItemDto {

    @NotBlank(message = "pubId는 필수입니다.")
    private final String pubId;

    @NotBlank(message = "key는 필수입니다.")
    private final String key;

    @NotBlank(message = "originalFilename은 필수입니다.")
    private final String originalFilename;

    @NotBlank(message = "mimeType은 필수입니다.")
    private final String mimeType;

    @NotNull(message = "size는 필수입니다.")
    @Min(value = 1, message = "size는 1 이상이어야 합니다.")
    private final Long size;

    @NotBlank(message = "type은 필수입니다.")
    private final String type;

    private final String productName;
  }
}
