package com.memecommerce.product.port.usecase.response;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductCategory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetProductResponse {
  private String id;
  private String name;
  private String description;
  private BigDecimal price;
  private String status;
  private ProductCategory categories;
  private String ownerNickname;
  private Instant createdAt;
  private List<String> certificatesToString;
  private List<String> imageListToString;
  private String coverImageKey;
  private List<String> imageKeyList;
  private boolean certVisibility;

  public static GetProductResponse fromOwner(Product product) {
    return GetProductResponse.builder()
        .id(product.getId())
        .name(product.getName())
        .description(product.getDescription())
        .price(product.getPrice())
        .status(product.getStatus() == null ? null : product.getStatus().getCode())
        .categories(product.getCategories())
        .ownerNickname(product.getOwnerNickname())
        .createdAt(product.getCreatedAt())
        .imageKeyList(product.getImageKeyList())
        .certificatesToString(product.getCertificateKeyList())
        .imageListToString(product.getImageKeyList())
        .coverImageKey(product.getCoverImageKey())
        .certVisibility(product.isCertVisibility())
        .build();
  }

  public static GetProductResponse fromPublic(Product product) {
    return GetProductResponse.builder()
        .id(product.getId())
        .name(product.getName())
        .description(product.getDescription())
        .price(product.getPrice())
        .status(product.getStatus() == null ? null : product.getStatus().getCode())
        .categories(product.getCategories())
        .ownerNickname(product.getOwnerNickname())
        .createdAt(product.getCreatedAt())
        .imageKeyList(product.getImageKeyList())
        .imageListToString(product.getImageKeyList())
        .coverImageKey(product.getCoverImageKey())
        .certVisibility(product.isCertVisibility())
        .build();
  }
}
