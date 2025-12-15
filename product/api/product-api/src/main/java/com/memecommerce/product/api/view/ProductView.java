package com.memecommerce.product.api.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.entity.ProductStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProductView {

  private String id;
  private String name;
  private String description;
  private Long quantity;
  private BigDecimal price;
  private String status;
  private String ownerNickname;
  private Long createdAt;
  private List<FileRef> certificates;
  private List<FileRef> imageList;
  private String coverImageKey;
  private List<String> imageKeyList;
  // Not Null
  private boolean certVisibility;
  /**
   * 도메인 필드들을 얕은 매핑으로 옮겨 담는 정적 팩토리.
   */
  public static ProductView toView(
      String id, String name, String description, String ownerNickname,
      Long quantity, BigDecimal price, ProductStatus status, String coverImageKey,
      List<String> imageKeyList, Instant createdAt,
      List<FileRef> certificates, List<FileRef> imageList,
      boolean certVisibility) {
    return ProductView.builder()
        .id(id)
        .name(name)
        .description(description)
        .ownerNickname(ownerNickname)
        .quantity(quantity)
        .price(price)
        .status(status.getCode())
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .createdAt(createdAt.toEpochMilli())
        .certificates(certificates)
        .imageList(imageList)
        .certVisibility(certVisibility)
        .build();
  }

  public static ProductView toViewByNotOwner(
      String id, String name, String description,
      Long quantity, BigDecimal price, ProductStatus status, String coverImageKey,
      List<String> imageKeyList, Instant createdAt) {
    return ProductView.builder()
        .id(id)
        .name(name)
        .description(description)
        .quantity(quantity)
        .price(price)
        .status(status.getCode())
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .createdAt(createdAt.toEpochMilli())
        .build();
  }
}
