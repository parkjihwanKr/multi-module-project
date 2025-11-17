package com.memecommerce.product.api.dto;

import com.memecommerce.common.types.FileMeta;
import com.memecommerce.common.utils.FileExts;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.product.domain.entity.Product.FileRef;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class ProductRequestDto {

  @Getter @Builder @AllArgsConstructor @NoArgsConstructor
  public static class CreateDto {
    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;

    @Size(min = 1, max = 80)
    private String name;

    @Size(max = 1000)
    private String description;

    @Min(10)
    private Long quantity;

    @Min(100)
    private Long price;

    private String coverImageKey;
    private List<@Size(min = 1, max = 512) String> imageKeyList;        // S3 키
    private List<@Size(min = 1, max = 512) String> certificateKeyList;  // S3 키

    @Valid private List<FileMeta> images;        // 업로드 메타(선택)
    @Valid private List<FileMeta> certificates;  // 업로드 메타(선택)

    // ---- 교차 검증 ----
    @AssertTrue(message = "상품명에 비속어가 포함되어 있습니다.")
    public boolean noProfanityInName() {
      return name == null || !ProfanityFilter.defaultFilter().contains(name);
    }

    @AssertTrue(message = "상품 설명에 비속어가 포함되어 있습니다.")
    public boolean noProfanityInDescription() {
      return description == null || !ProfanityFilter.defaultFilter().contains(description);
    }

    @AssertTrue(message = "coverImageKey must be included in imageKeyList")
    public boolean coverInImageList() {
      if (coverImageKey == null) return true;
      return imageKeyList != null && imageKeyList.contains(coverImageKey);
    }

    @AssertTrue(message = "허용되지 않는 이미지 형식 혹은 파일 크기 초과입니다.")
    public boolean imagesValid() {
      if (images == null) return true;
      for (FileMeta i : images) {
        if (i == null) continue;
        if (i.getSize() == null || i.getSize() <= 0 || i.getSize() > MAX_FILE_SIZE_BYTES) return false;
        if (!FileExts.isAllowedImageMime(i.getContentType())) return false;
      }
      return true;
    }

    @AssertTrue(message = "허용되지 않는 증명서 파일 형식 혹은 파일 크기 초과입니다.")
    public boolean certificatesValid() {
      if (certificates == null) return true;
      for (FileMeta c : certificates) {
        if (c == null) continue;
        if (c.getSize() == null || c.getSize() <= 0 || c.getSize() > MAX_FILE_SIZE_BYTES) return false;
        if (!FileExts.isAllowedDocMime(c.getContentType())) return false;
      }
      return true;
    }
  }

  @Getter @Builder @AllArgsConstructor @NoArgsConstructor
  public static class GetListDto {
    @Min(1) private int page;
    @Min(1) @Max(100) private int size;
    private Boolean mine;
  }

  @Getter @Builder @AllArgsConstructor @NoArgsConstructor
  public static class UpdateOneDto {
    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;

    @Size(min = 1, max = 80)
    private String name;

    @Size(max = 1000)
    private String description;

    @Min(10)
    private Long quantity;

    @Min(100)
    private Long price;

    private String coverImageKey;
    private List<@Size(min = 1, max = 512) String> imageKeyList;        // S3 키
    private List<@Size(min = 1, max = 512) String> certificateKeyList;  // S3 키

    @Valid private List<FileMeta> images;
    @Valid private List<FileMeta> certificates;

    @AssertTrue(message = "상품명에 비속어가 포함되어 있습니다.")
    public boolean noProfanityInName() {
      return name == null || !ProfanityFilter.defaultFilter().contains(name);
    }

    @AssertTrue(message = "상품 설명에 비속어가 포함되어 있습니다.")
    public boolean noProfanityInDescription() {
      return description == null || !ProfanityFilter.defaultFilter().contains(description);
    }

    @AssertTrue(message = "coverImageKey must be included in imageKeyList")
    public boolean coverInImageList() {
      if (coverImageKey == null) return true;
      return imageKeyList != null && imageKeyList.contains(coverImageKey);
    }

    @AssertTrue(message = "허용되지 않는 이미지 형식 혹은 파일 크기 초과입니다.")
    public boolean imagesValid() {
      if (images == null) return true;
      for (FileMeta i : images) {
        if (i == null) continue;
        if (i.getSize() == null || i.getSize() <= 0 || i.getSize() > MAX_FILE_SIZE_BYTES) return false;
        if (!FileExts.isAllowedImageMime(i.getContentType())) return false;
      }
      return true;
    }

    @AssertTrue(message = "허용되지 않는 증명서 파일 형식 혹은 파일 크기 초과입니다.")
    public boolean certificatesValid() {
      if (certificates == null) return true;
      for (FileMeta c : certificates) {
        if (c == null) continue;
        if (c.getSize() == null || c.getSize() <= 0 || c.getSize() > MAX_FILE_SIZE_BYTES) return false;
        if (!FileExts.isAllowedDocMime(c.getContentType())) return false;
      }
      return true;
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
