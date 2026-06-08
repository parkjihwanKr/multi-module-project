package com.memecommerce.product.api.dto;

import com.memecommerce.common.types.S3ObjectMeta;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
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

    @Valid
    @Size(min = 1, message = "최소 한 개의 tag를 지정해야합니다.")
    @Size(max = 3, message = "최대 세 개까지 tag를 지정할 수 있습니다.")
    private List<String> productTags;

    private boolean searchable;

    private String color;

    private String size;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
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

    @Valid
    @Size(min = 1, message = "최소 한 개의 tag를 지정해야합니다.")
    @Size(max = 3, message = "최대 세 개까지 tag를 지정할 수 있습니다.")
    private List<String> productTags;

    private Boolean searchable;

    private String color;

    private String size;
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
