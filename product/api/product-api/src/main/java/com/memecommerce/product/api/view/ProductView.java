package com.memecommerce.product.api.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memecommerce.product.port.usecase.result.CreateProductResult;
import com.memecommerce.product.port.usecase.result.GetProductResult;
import java.math.BigDecimal;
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
  private BigDecimal price;
  private String status;
  private String ownerNickname;
  private Long createdAt;
  // private List<FileRef> certificates;
  // private List<FileRef> imageList;
  private String coverImageKey;
  private List<String> imageKeyList;
  // Not Null
  private boolean certVisibility;

  private boolean isAvailName;

//  public static ProductView toViewByNotOwner(
//      String id, String name, String description,
//      BigDecimal price, ProductStatus status, String coverImageKey,
//      List<String> imageKeyList, Instant createdAt) {
//    return ProductView.builder()
//        .id(id)
//        .name(name)
//        .description(description)
//        .price(price)
//        .status(status.getCode())
//        .coverImageKey(coverImageKey)
//        .imageKeyList(imageKeyList)
//        .createdAt(createdAt.toEpochMilli())
//        .build();
//  }
}
