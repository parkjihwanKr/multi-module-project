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
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterUploadedFilesRequestDto {

  @Valid
  @NotNull(message = "files는 필수입니다.")
  @Size(min = 1, max = 10, message = "files는 1~10개여야 합니다.")
  private List<FileItemDto> files;

  @Getter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class FileItemDto {

    @NotBlank(message = "pubId는 필수입니다.")
    private String pubId;

    @NotBlank(message = "key는 필수입니다.")
    private String key;

    @NotBlank(message = "originalFilename은 필수입니다.")
    private String originalFilename;

    @NotBlank(message = "mimeType은 필수입니다.")
    private String mimeType;

    @NotNull(message = "size는 필수입니다.")
    @Min(value = 1, message = "size는 1 이상이어야 합니다.")
    private Long size;

    @NotBlank(message = "type은 필수입니다.")
    private String type;

    private String productName;
  }
}
