package com.memecommerce.product.port.export.usecase.command;

import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.policy.ProductOptionPolicy;
import java.util.List;

/** 외부 BC는 문자열 계약을 사용하고 상품 도메인 정책에는 직접 의존하지 않는다. */
public final class ProductOptionSelection {
  private final String category;
  private final List<String> colors;
  private final List<String> sizes;

  private ProductOptionSelection(String category, List<String> colors, List<String> sizes) {
    ProductCategory selected = ProductCategory.from(category == null ? "ETC" : category);
    var options = ProductOptionPolicy.forCategory(selected).normalize(colors, sizes);
    this.category = selected.getCode();
    this.colors = options.colors();
    this.sizes = options.sizes();
  }

  public static ProductOptionSelection of(String category, List<String> colors, List<String> sizes) {
    return new ProductOptionSelection(category, colors, sizes);
  }
  public String getCategory() { return category; }
  public List<String> getColors() { return colors; }
  public List<String> getSizes() { return sizes; }
}
