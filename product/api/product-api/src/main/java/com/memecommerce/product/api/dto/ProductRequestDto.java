package com.memecommerce.product.api.dto;

import com.memecommerce.common.types.S3ObjectMeta;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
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
    @Size(min = 1, max = 80)
    private String name;

    @Size(max = 1000)
    private String description;

    private Long quantity;
    private BigDecimal price;
    private String categories;
    private String coverImageKey;
    private List<@Size(min = 1, max = 512) String> imageKeyList;
    private List<@Size(min = 1, max = 512) String> certificateKeyList;

    @Valid
    private List<S3ObjectMeta> images;
    @Valid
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
    private String name;
    private String description;
    private Long quantity;
    private BigDecimal price;
    private String categories;
    private String coverImageKey;
    private List<@Size(min = 1, max = 512) String> imageKeyList;
    private List<@Size(min = 1, max = 512) String> certificateKeyList;

    @Valid
    private List<S3ObjectMeta> images;
    @Valid
    private List<S3ObjectMeta> certificates;

    private Boolean isCertVisibility;

    @AssertTrue(message = "coverImageKey must be included in imageKeyList")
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
    private String fileRefPk;
    private String fileRefSk;
  }
}
