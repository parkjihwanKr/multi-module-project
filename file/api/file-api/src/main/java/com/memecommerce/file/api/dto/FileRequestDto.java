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

public class FileRequestDto {
  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class PresignDto {
    @NotBlank(message = "workflowType은 필수입니다.")
    private final String workflowType;

    @NotBlank(message = "workflowPayload는 필수입니다.")
    private final String workflowPayload;

    @Valid
    @NotNull(message = "files는 필수입니다.")
    @Size(min = 1, max = 10, message = "files는 1~10개여야 합니다.")
    private final List<PresignFileDto> files;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class PresignFileDto {

    @NotBlank(message = "clientFileId는 필수입니다.")
    private final String clientFileId;

    @NotBlank(message = "filename은 필수입니다.")
    private final String filename;

    private final String mimeType;

    @NotNull(message = "size는 필수입니다.")
    @Min(value = 1, message = "size는 1 이상이어야 합니다.")
    private final Long size;

    // 파일 유형 예: role-doc, product-image, product-cert, meme-image
    /* 해당 파일은 사용자가 요청 값을 넣는게 아니라, API로 전달할 때,
     * 특정 routePath에 따른, JS파일 안에서 타입을 넣을 수 있도록 한다. */
    @NotNull(message = "fileType은 필수 입력란입니다.")
    private final String type;

    private final String productName;

    @Size(min = 36, max = 36, message = "productId는 UUID 형식이어야 합니다.")
    private final String productId;

    @Size(min = 36, max = 36, message = "memeEmojiId는 UUID 형식이어야 합니다.")
    private final String memeEmojiId;
  }
}
