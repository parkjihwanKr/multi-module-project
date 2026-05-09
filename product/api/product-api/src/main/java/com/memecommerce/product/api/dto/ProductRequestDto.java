package com.memecommerce.product.api.dto;

import com.memecommerce.common.types.S3ObjectMeta;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class ProductRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateDraftDto {
    @Size(min = 1, max = 80, message = "상품명은 1자 이상 80자 이하여야 합니다.")
    private String name;

    @Size(max = 1000, message = "상품 설명은 1000자 이하여야 합니다.")
    private String description;

    @Positive(message = "수량은 0보다 커야 합니다.")
    private Long quantity;

    @DecimalMin(value = "0.0", inclusive = false, message = "가격은 0보다 커야 합니다.")
    private BigDecimal price;

    @Size(max = 32, message = "카테고리는 32자 이하여야 합니다.")
    private String categories;

    @Size(min = 1, max = 512, message = "대표 이미지 키는 1자 이상 512자 이하여야 합니다.")
    private String coverImageKey;

    @Size(max = 20, message = "이미지 키 목록은 20개 이하여야 합니다.")
    private List<@Size(min = 1, max = 512) String> imageKeyList;

    @Size(max = 20, message = "인증서 키 목록은 20개 이하여야 합니다.")
    private List<@Size(min = 1, max = 512) String> certificateKeyList;

    @Valid
    @Size(max = 20, message = "이미지는 20개 이하여야 합니다.")
    private List<S3ObjectMeta> images;

    @Valid
    @Size(max = 20, message = "인증서는 20개 이하여야 합니다.")
    private List<S3ObjectMeta> certificates;

    private boolean isCertificateVisible;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class GetListDto {
    @Min(1)
    private int page;

    @Min(1)
    @Max(100)
    private int size;

    private Boolean mine;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class UpdateOneDto {
    @Size(min = 1, max = 80, message = "상품명은 1자 이상 80자 이하여야 합니다.")
    private String name;

    @Size(max = 1000, message = "상품 설명은 1000자 이하여야 합니다.")
    private String description;

    @Positive(message = "수량은 0보다 커야 합니다.")
    private Long quantity;

    @DecimalMin(value = "0.0", inclusive = false, message = "가격은 0보다 커야 합니다.")
    private BigDecimal price;

    @Size(max = 32, message = "카테고리는 32자 이하여야 합니다.")
    private String categories;

    @Size(min = 1, max = 512, message = "대표 이미지 키는 1자 이상 512자 이하여야 합니다.")
    private String coverImageKey;

    @Size(max = 20, message = "이미지 키 목록은 20개 이하여야 합니다.")
    private List<@Size(min = 1, max = 512) String> imageKeyList;

    @Size(max = 20, message = "인증서 키 목록은 20개 이하여야 합니다.")
    private List<@Size(min = 1, max = 512) String> certificateKeyList;

    @Valid
    @Size(max = 20, message = "이미지는 20개 이하여야 합니다.")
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

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateHotDealDto {
    @NotNull(message = "핫딜 시작 일시는 필수입니다.")
    @FutureOrPresent(message = "핫딜 시작 일시는 현재 또는 미래여야 합니다.")
    private Instant hotDealStartAt;

    @NotNull(message = "핫딜 종료 일시는 필수입니다.")
    @Future(message = "핫딜 종료 일시는 미래여야 합니다.")
    private Instant hotDealEndAt;

    @AssertTrue(message = "핫딜 시작 일시는 종료 일시보다 이전이어야 합니다.")
    public boolean isValidHotDealPeriod() {
      if (hotDealStartAt == null || hotDealEndAt == null) {
        return true;
      }
      return hotDealStartAt.isBefore(hotDealEndAt);
    }
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchHotDealDto {
    @FutureOrPresent(message = "핫딜 시작 일시는 현재 또는 미래여야 합니다.")
    private Instant hotDealStartAt;

    @Future(message = "핫딜 종료 일시는 미래여야 합니다.")
    private Instant hotDealEndAt;

    @AssertTrue(message = "수정할 핫딜 필드가 최소 1개 이상 필요합니다.")
    public boolean hasPatchField() {
      return hotDealStartAt != null || hotDealEndAt != null;
    }

    @AssertTrue(message = "핫딜 시작 일시는 종료 일시보다 이전이어야 합니다.")
    public boolean isValidHotDealPeriod() {
      if (hotDealStartAt == null || hotDealEndAt == null) {
        return true;
      }
      return hotDealStartAt.isBefore(hotDealEndAt);
    }
  }
}
