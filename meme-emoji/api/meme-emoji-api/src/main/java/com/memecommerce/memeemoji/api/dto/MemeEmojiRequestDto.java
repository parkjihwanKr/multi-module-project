package com.memecommerce.memeemoji.api.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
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
    @NotNull(message = "imageOneDtoList is required")
    @Size(min = 1, max = 10, message = "imageOneDtoList must contain 1 to 10 items")
    private List<ImageOneDto> imageOneDtoList;

    @Getter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ImageOneDto {
      @NotBlank(message = "fileKey is required")
      @Size(max = 500, message = "fileKey must be 500 chars or less")
      private String fileKey;

      @NotBlank(message = "originalFilename is required")
      @Size(max = 255, message = "originalFilename must be 255 chars or less")
      private String originalFilename;

      @NotBlank(message = "mimeType is required")
      @Pattern(
          regexp = "(?i)^image/(png|jpeg|jpg|webp|gif)$",
          message = "unsupported image mime type")
      @JsonAlias({"contentType", "mimeType"})
      private String mimeType;

      @NotNull(message = "size is required")
      @Min(value = 1, message = "size must be greater than 0")
      @Max(value = 10 * 1024 * 1024, message = "size must be 10MB or less")
      private Long size;

      @NotNull(message = "isPrimary is required")
      private Boolean isPrimary;
    }
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateDraftOneDto {
    @NotBlank(message = "memeId is required")
    private String memeId;

    @NotBlank(message = "emojiId is required")
    private String emojiId;

    @NotBlank(message = "name is required")
    @Size(max = 20, message = "name must be 20 chars or less")
    private String name;

    @Size(max = 100, message = "description must be 100 chars or less")
    private String description;

    @Size(max = 1000, message = "details must be 1000 chars or less")
    private String details;

    @NotNull(message = "amount is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "amount must be greater than 0")
    private BigDecimal amount;

    @NotNull(message = "price is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "price must be greater than 0")
    private BigDecimal price;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchOneDto {
    @Valid
    @NotNull(message = "imageOneDtoList is required")
    @Size(min = 1, max = 10, message = "imageOneDtoList must contain 1 to 10 items")
    private List<CreateOneDto.ImageOneDto> imageOneDtoList;

    @NotBlank(message = "name is required")
    @Size(max = 20, message = "name must be 20 chars or less")
    private String name;

    @NotBlank(message = "description is required")
    @Size(max = 100, message = "description must be 100 chars or less")
    private String description;

    @Size(max = 1000, message = "details must be 1000 chars or less")
    private String details;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ConfirmPaymentDto {
    @NotBlank(message = "orderId is required")
    @Size(max = 64, message = "orderId must be 64 chars or less")
    private String orderId;

    @NotBlank(message = "paymentKey is required")
    @Size(max = 128, message = "paymentKey must be 128 chars or less")
    private String paymentKey;

    @NotNull(message = "amount is required")
    private Long amount;

    @NotBlank(message = "idempotencyKey is required")
    @Size(min = 8, max = 128, message = "idempotencyKey must be between 8 and 128 chars")
    private String idempotencyKey;

    @Size(max = 3, message = "currency must be 3 chars or less")
    private String currency;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class RejectOneDto {
    @NotBlank(message = "reason is required")
    private String reason;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class FinalReviewDto {
    @Valid
    @NotNull(message = "imageDecisions is required")
    @Size(min = 1, max = 10, message = "imageDecisions must contain 1 to 10 items")
    private List<FinalImageDecisionDto> imageDecisions;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class FinalImageDecisionDto {
    @NotBlank(message = "imageId is required")
    private String imageId;

    @NotNull(message = "approve is required")
    private Boolean approve;

    private String rejectReason;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchImageDecisionDto {
    @NotBlank(message = "fileId is required")
    @Size(max = 64, message = "fileId must be 64 chars or less")
    private String fileId;

    @NotBlank(message = "bucket is required")
    @Size(max = 255, message = "bucket must be 255 chars or less")
    private String bucket;

    @NotBlank(message = "key is required")
    @Size(max = 500, message = "key must be 500 chars or less")
    private String key;

    @NotBlank(message = "contentType is required")
    @Pattern(
        regexp = "(?i)^image/(png|jpeg|jpg|webp|gif)$",
        message = "unsupported image content type")
    @JsonAlias({"contentType", "mimeType"})
    private String contentType;

    @NotNull(message = "size is required")
    @Min(value = 1, message = "size must be greater than 0")
    @Max(value = 10 * 1024 * 1024, message = "size must be 10MB or less")
    private Long size;

    @NotNull(message = "primary is required")
    @JsonAlias({"primary", "isPrimary"})
    private Boolean primary;
  }
}
