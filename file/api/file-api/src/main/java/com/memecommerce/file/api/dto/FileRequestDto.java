package com.memecommerce.file.api.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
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

public class FileRequestDto {
  @Getter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class PresignDto {
    @Valid
    @NotNull(message = "files는 필수입니다.")
    @Size(min = 1, max = 10, message = "files는 1~10개여야 합니다.")
    private List<PresignFileDto> files;
  }

  @Getter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class PresignFileDto {

    @NotBlank(message = "filename은 필수입니다.")
    private String filename;

    @JsonAlias({"contentType", "mimeType"})
    private String mimeType;

    @NotNull(message = "size는 필수입니다.")
    @Min(value = 1, message = "size는 1 이상이어야 합니다.")
    private Long size;

    // ex) role-doc | product-image | product-cert | meme-image
    private String type;

    private String productName;
  }
}
