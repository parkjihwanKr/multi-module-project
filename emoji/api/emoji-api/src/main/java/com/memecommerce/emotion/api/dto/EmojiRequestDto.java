package com.memecommerce.emotion.api.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class EmojiRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {
    @NotBlank(message = "이모지 이름은 필수입니다.")
    @Size(max = 20, message = "이모지 이름은 20자 이하여야 합니다.")
    private String name;

    @NotBlank(message = "이모지 설명은 필수입니다.")
    @Size(max = 100, message = "이모지 설명은 100자 이하여야 합니다.")
    private String description;

    @NotBlank(message = "2차 가공 여부 필드는 필수적으로 체크 되어야합니다.")
    private boolean isDerivative;

    @Valid
    @NotNull(message = "images는 필수입니다.")
    @Size(min = 1, max = 10, message = "images는 1개 이상 10개 이하여야 합니다.")
    private List<ImageDto> images;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchOneDto {
    @Size(max = 20, message = "이모지 이름은 20자 이하여야 합니다.")
    private String name;

    @Size(max = 100, message = "이모지 설명은 100자 이하여야 합니다.")
    private String description;

    @Valid
    @Size(max = 10, message = "images는 10개 이하여야 합니다.")
    private List<ImageDto> images;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ReplacePrimaryImageDto {
    @NotBlank(message = "emojiImageId is required")
    private String emojiImageId;

    @NotBlank(message = "replacedEmojiImageId is required")
    private String replacedEmojiImageId;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ApprovePackImageDto {
    @NotBlank(message = "id is required")
    private String id;

    @NotNull(message = "approve is required")
    private Boolean approve;

    @Size(max = 500, message = "rejectReason must be less than or equal to 500")
    private String rejectReason;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ApprovePackDto {
    @Valid
    @NotNull(message = "images are required")
    @Size(min = 1, max = 10, message = "images must contain between 1 and 10 items")
    private List<ApprovePackImageDto> images;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ImageDto {
    private String id;

    @NotBlank(message = "fileKey는 필수입니다.")
    @Size(max = 500, message = "fileKey는 500자 이하여야 합니다.")
    private String fileKey;

    @NotBlank(message = "originalFilename은 필수입니다.")
    @Size(max = 255, message = "originalFilename은 255자 이하여야 합니다.")
    private String originalFilename;

    @NotBlank(message = "mimeType은 필수입니다.")
    @Pattern(
        regexp = "(?i)^image/(png|jpeg|jpg|webp|gif)$",
        message = "지원하지 않는 이미지 형식입니다.")
    @JsonAlias({"contentType", "mimeType"})
    private String mimeType;

    @NotNull(message = "size는 필수입니다.")
    @Min(value = 1, message = "size는 1 이상이어야 합니다.")
    @Max(value = 10 * 1024 * 1024, message = "size는 10MB 이하여야 합니다.")
    private Long size;

    @NotNull(message = "대표 이미지 플래그는 필수입니다.")
    private Boolean isPrimary;
  }
}

