package com.memecommerce.product.api.query;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public final class ProductView {
  private String productId;
  private String userSub;
  private String name;
  private String description;
  private String status;
  private Long price;
  private Long quantity;
  private Long createdAt;
  private Long updatedAt;
}