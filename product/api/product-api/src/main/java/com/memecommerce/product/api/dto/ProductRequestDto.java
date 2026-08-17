package com.memecommerce.product.api.dto;

import com.memecommerce.common.types.S3ObjectMeta;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class ProductRequestDto {

  @Getter
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ImageDimensionDto {
    @NotBlank(message = "imageDimensions key is required")
    private String key;

    @Positive(message = "image width must be positive")
    private Integer width;

    @Positive(message = "image height must be positive")
    private Integer height;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateDraftDto {
    @Size(min = 36, max = 36, message = "상품 ID는 UUID 형식이어야 합니다.")
    private String productId;

    @Size(min = 1, max = 30, message = "상품명은 1자 이상 30자 이하여야 합니다.")
    private String name;

    @Size(max = 1000, message = "상품 설명은 1000자 이하여야 합니다.")
    private String description;

    @Positive(message = "수량은 0보다 커야 합니다.")
    private Long quantity;

    @Size(min = 1, max = 32, message = "가격은 1자 이상 32자 이하여야 합니다.")
    private String price;

    @Size(max = 32, message = "카테고리는 32자 이하여야 합니다.")
    private String category;

    @Size(min = 1, max = 512, message = "대표 이미지 키는 1자 이상 512자 이하여야 합니다.")
    private String coverImageKey;

    @NotBlank(message = "thumbnailProductImageKey is required")
    @Size(min = 1, max = 512, message = "thumbnailProductImageKey must be at most 512 characters")
    private String thumbnailProductImageKey;

    @Size(max = 20, message = "이미지 키 목록은 20개 이하여야 합니다.")
    @Size(max = 10, message = "imageKeyList must contain at most 10 image keys")
    private List<@Size(min = 1, max = 512) String> imageKeyList;

    @Size(max = 20, message = "인증서 키 목록은 20개 이하여야 합니다.")
    private List<@Size(min = 1, max = 512) String> certificateKeyList;

    @Valid
    @Size(max = 20, message = "이미지는 20개 이하여야 합니다.")
    @Size(max = 10, message = "images must contain at most 10 product images")
    private List<S3ObjectMeta> images;

    @Valid
    private List<ImageDimensionDto> imageDimensions;

    @Valid
    @Size(max = 20, message = "인증서는 20개 이하여야 합니다.")
    private List<S3ObjectMeta> certificates;

    @JsonProperty("isCertificateVisible")
    private boolean isCertificateVisible;

    @Valid
    @Size(min = 1, message = "최소 한 개의 tag를 지정해야합니다.")
    @Size(max = 3, message = "최대 세 개까지 tag를 지정할 수 있습니다.")
    private List<String> productTags;

    private boolean searchable;

    private String color;

    private String size;

    @NotBlank(message = "판매 시작일은 필수입니다.")
    @Size(max = 35, message = "판매 시작 일시는 35자 이하여야 합니다.")
    private String saleStartAt;

    @NotBlank(message = "판매 종료일은 필수입니다.")
    @Size(max = 35, message = "판매 종료 일시는 35자 이하여야 합니다.")
    private String saleEndAt;

    @AssertTrue(message = "판매 시작 일시는 ISO-8601 UTC 형식이어야 합니다.")
    public boolean isSaleStartAtValid() {
      return isValidInstant(saleStartAt);
    }

    @AssertTrue(message = "판매 종료 일시는 ISO-8601 UTC 형식이어야 합니다.")
    public boolean isSaleEndAtValid() {
      return isValidInstant(saleEndAt);
    }

    @AssertTrue(message = "판매 종료 일시는 판매 시작 일시보다 이후여야 합니다.")
    public boolean isSalePeriodValid() {
      if (saleStartAt == null || saleStartAt.isBlank()
          || saleEndAt == null || saleEndAt.isBlank()) {
        return true;
      }

      try {
        Instant startAt = Instant.parse(saleStartAt);
        Instant endAt = Instant.parse(saleEndAt);

        return startAt.isBefore(endAt);
      } catch (DateTimeParseException exception) {
        // 형식 오류는 개별 일시 검증 메서드에서 처리
        return true;
      }
    }

    private static boolean isValidInstant(String value) {
      if (value == null || value.isBlank()) {
        return true;
      }

      try {
        Instant.parse(value);
        return true;
      } catch (DateTimeParseException exception) {
        return false;
      }
    }
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties("type")
  public static class PatchOneDto {
    @Size(min = 1, max = 80, message = "상품명은 1자 이상 80자 이하여야 합니다.")
    private String name;

    @Size(max = 1000, message = "상품 설명은 1000자 이하여야 합니다.")
    private String description;

    @Positive(message = "수량은 0보다 커야 합니다.")
    private Long quantity;

    @Size(min = 1, max = 32, message = "가격은 1자 이상 32자 이하여야 합니다.")
    private String price;

    @Size(max = 32, message = "카테고리는 32자 이하여야 합니다.")
    private String category;

    @Size(min = 1, max = 512, message = "대표 이미지 키는 1자 이상 512자 이하여야 합니다.")
    private String coverImageKey;

    @Size(min = 1, max = 512, message = "thumbnailProductImageKey must be at most 512 characters")
    private String thumbnailProductImageKey;

    @Size(max = 20, message = "이미지 키 목록은 20개 이하여야 합니다.")
    @Size(max = 10, message = "imageKeyList must contain at most 10 image keys")
    private List<@Size(min = 1, max = 512) String> imageKeyList;

    @Size(max = 20, message = "인증서 키 목록은 20개 이하여야 합니다.")
    private List<@Size(min = 1, max = 512) String> certificateKeyList;

    @Valid
    @Size(max = 20, message = "이미지는 20개 이하여야 합니다.")
    @Size(max = 10, message = "images must contain at most 10 product images")
    private List<S3ObjectMeta> images;

    @Valid
    @Size(max = 20, message = "인증서는 20개 이하여야 합니다.")
    private List<S3ObjectMeta> certificates;

    private Boolean isCertVisibility;

    @AssertTrue(message = "대표 이미지 키는 이미지 키 목록에 포함되어야 합니다.")
    public boolean coverInImageList() {
      if (coverImageKey == null) {
        return true;
      }
      return imageKeyList != null && imageKeyList.contains(coverImageKey);
    }

    @Valid
    @Size(min = 1, message = "최소 한 개의 tag를 지정해야합니다.")
    @Size(max = 3, message = "최대 세 개까지 tag를 지정할 수 있습니다.")
    private List<String> productTags;

    private Boolean searchable;

    // 필요 없는 상품도 존재하기에 Validation 없음
    private String color;

    // 필요 없는 상품도 존재하기에 Validation 없음
    private String size;

    @Size(max = 35, message = "판매 시작 일시는 35자 이하여야 합니다.")
    private String saleStartAt;

    @Size(max = 35, message = "판매 종료 일시는 35자 이하여야 합니다.")
    private String saleEndAt;

    @AssertTrue(message = "판매 시작 일시는 ISO-8601 UTC 형식이어야 합니다.")
    public boolean isSaleStartAtValid() {
      return isValidInstant(saleStartAt);
    }

    @AssertTrue(message = "판매 종료 일시는 ISO-8601 UTC 형식이어야 합니다.")
    public boolean isSaleEndAtValid() {
      return isValidInstant(saleEndAt);
    }

    @AssertTrue(message = "판매 종료 일시는 판매 시작 일시보다 이후여야 합니다.")
    public boolean isSalePeriodValid() {
      if (saleStartAt == null || saleStartAt.isBlank()
          || saleEndAt == null || saleEndAt.isBlank()) {
        return true;
      }

      try {
        Instant startAt = Instant.parse(saleStartAt);
        Instant endAt = Instant.parse(saleEndAt);

        return startAt.isBefore(endAt);
      } catch (DateTimeParseException exception) {
        // 형식 오류는 개별 일시 검증 메서드에서 처리
        return true;
      }
    }

    private static boolean isValidInstant(String value) {
      if (value == null || value.isBlank()) {
        return true;
      }

      try {
        Instant.parse(value);
        return true;
      } catch (DateTimeParseException exception) {
        return false;
      }
    }
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchTagsDto {
    @Valid
    @Size(min = 1, message = "최소 한 개의 tag를 지정해야합니다.")
    @Size(max = 3, message = "최대 세 개까지 tag를 지정할 수 있습니다.")
    private List<String> productTags;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class toFileKeyDto {
    @NotBlank(message = "fileRefPk는 필수입니다.")
    @Size(max = 256, message = "fileRefPk는 256자 이하여야 합니다.")
    private String fileRefPk;

    @NotBlank(message = "fileRefSk는 필수입니다.")
    @Size(max = 256, message = "fileRefSk는 256자 이하여야 합니다.")
    private String fileRefSk;
  }
}
