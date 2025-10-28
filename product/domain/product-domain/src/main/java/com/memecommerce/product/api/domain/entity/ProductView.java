package com.memecommerce.product.api.domain.entity;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
@EqualsAndHashCode
@AllArgsConstructor(access = AccessLevel.PRIVATE) // 불변 생성자
@Builder(toBuilder = true)
public class ProductView {
  private String name;    // 상품명
  private String description;
  private Long quantity;
  private Long price;
}
