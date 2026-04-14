package com.memecommerce.memeemoji.api.dto;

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

public class MemeEmojiRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {
    @Valid
    @NotNull(message = "imageOneDtoList는 필수 입력입니다.")
    @Size(min = 1, max = 10, message = "imageOneDtoList는 1개 이상 10개 이하로 입력 가능합니다.")
    private List<ImageOneDto> imageOneDtoList;

    @Getter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ImageOneDto {
      @NotBlank(message = "fileKey는 필수 입력입니다.")
      @Size(max = 500, message = "fileKey는 500자 이하로 입력 가능합니다.")
      private String fileKey;

      @NotBlank(message = "originalFilename은 필수 입력입니다.")
      @Size(max = 255, message = "originalFilename은 255자 이하로 입력 가능합니다.")
      private String originalFilename;

      @NotBlank(message = "mimeType은 필수 입력입니다.")
      @Pattern(
          regexp = "(?i)^image/(png|jpeg|jpg|webp|gif)$",
          message = "지원하지 않는 이미지 형식입니다.")
      @JsonAlias({"contentType", "mimeType"})
      private String mimeType;

      @NotNull(message = "size는 필수 입력입니다.")
      @Min(value = 1, message = "size는 1 이상이어야 합니다.")
      @Max(value = 10 * 1024 * 1024, message = "size는 10MB 이하여야 합니다.")
      private Long size;

      @NotNull(message = "isPrimary는 필수 입력입니다.")
      private Boolean isPrimary;
    }

  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateDraftOneDto {

    @NotBlank(message = "memeId는(은) 필수 입력란입니다.")
    private String memeId;

    @NotBlank(message = "emojiId는(은) 필수 입력란입니다.")
    private String emojiId;

    @NotBlank(message = "name는(은) 필수 입력란입니다.")
    @Size(max = 20, message = "name는(은) 20자 이내로 입력 가능합니다.")
    private String name;

    @Size(max = 100, message = "description는(은) 100자 이내로 입력 가능합니다.")
    private String description;

    @Size(max = 1000, message = "details는(은) 1000자 이내로 입력 가능합니다.")
    private String details;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchOneDto {
    @Valid
    @NotNull(message = "imageOneDtoList???꾩닔 ?낅젰?낅땲??")
    @Size(min = 1, max = 10, message = "imageOneDtoList??1媛??댁긽 10媛??댄븯濡??낅젰 媛?ν빀?덈떎.")
    private List<CreateOneDto.ImageOneDto> imageOneDtoList;

    @NotBlank(message = "name???) ?꾩닔 ?낅젰??낅땲??")
    @Size(max = 20, message = "name???) 20???대궡濡??낅젰 媛?ν빀?덈떎.")
    private String name;

    @NotBlank(message = "description???) ?꾩닔 ?낅젰??낅땲??")
    @Size(max = 100, message = "description???) 100???대궡濡??낅젰 媛?ν빀?덈떎.")
    private String description;

    @Size(max = 1000, message = "details???) 1000???대궡濡??낅젰 媛?ν빀?덈떎.")
    private String details;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class RejectOneDto {
    @NotBlank(message = "reason는(은) 필수 입력란입니다.")
    private String reason;
  }
}
