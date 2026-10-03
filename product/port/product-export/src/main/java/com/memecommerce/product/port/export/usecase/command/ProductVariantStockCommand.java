package com.memecommerce.product.port.export.usecase.command;

import com.memecommerce.common.types.ProductInventoryKey;
import java.math.BigDecimal;
import java.util.*;

/** 초안 생성 시 전달하는 옵션별 초기 재고. 현재 재고는 Inventory가 관리한다. */
@lombok.Getter
@lombok.EqualsAndHashCode
public final class ProductVariantStockCommand {
  private final String color;
  private final String size;
  private final long quantity;

  public ProductVariantStockCommand(String color, String size, long quantity) {
    color = ProductInventoryKey.option(Objects.requireNonNull(color));
    size = sizeCode(Objects.requireNonNull(size));
    if (quantity < 0) throw new IllegalArgumentException("옵션 재고는 0 이상이어야 합니다.");
    this.color = color;
    this.size = size;
    this.quantity = quantity;
  }

  public static ProductVariantStockCommand of(String color, String size, long quantity) {
    return new ProductVariantStockCommand(color, size, quantity);
  }

  public static String sizeCode(String value) {
    String code = ProductInventoryKey.option(value);
    return "XLL".equals(code) ? "XXL" : code;
  }

  public static List<ProductVariantStockCommand> fromPayload(
      Object raw, List<String> colors, List<String> sizes, Long total) {
    if (raw == null) {
      if (colors.size() != 1 || sizes.size() != 1 || total == null)
        throw new IllegalArgumentException("여러 상품 옵션에는 variants별 수량을 지정해야 합니다.");
      return List.of(new ProductVariantStockCommand(colors.get(0), sizes.get(0), total));
    }
    if (!(raw instanceof List<?> entries) || entries.isEmpty())
      throw new IllegalArgumentException("variants는 비어 있지 않은 목록이어야 합니다.");
    List<ProductVariantStockCommand> result = new ArrayList<>();
    Set<String> keys = new HashSet<>();
    long sum = 0;
    for (Object entry : entries) {
      if (!(entry instanceof Map<?, ?> value)
          || !(value.get("color") instanceof String color)
          || !(value.get("size") instanceof String size)
          || value.get("quantity") == null)
        throw new IllegalArgumentException("옵션 색상·사이즈·수량은 필수입니다.");
      long quantity;
      try {
        quantity = new BigDecimal(value.get("quantity").toString()).longValueExact();
      } catch (RuntimeException exception) {
        throw new IllegalArgumentException("옵션 수량은 정수여야 합니다.", exception);
      }
      ProductVariantStockCommand variant = new ProductVariantStockCommand(color, size, quantity);
      if (!colors.stream().map(ProductInventoryKey::option).toList().contains(variant.color)
          || !sizes.stream()
              .map(ProductVariantStockCommand::sizeCode)
              .toList()
              .contains(variant.size))
        throw new IllegalArgumentException("옵션 재고는 상품 색상·사이즈 목록에 포함되어야 합니다.");
      if (!keys.add(variant.color + "#" + variant.size))
        throw new IllegalArgumentException("동일 색상·사이즈 재고를 중복 지정할 수 없습니다.");
      sum = Math.addExact(sum, quantity);
      result.add(variant);
    }
    if (total != null && sum != total)
      throw new IllegalArgumentException("상품 총수량과 옵션별 수량 합계가 다릅니다.");
    return List.copyOf(result);
  }

  public static long total(List<ProductVariantStockCommand> variants) {
    long result = 0;
    for (ProductVariantStockCommand variant : variants)
      result = Math.addExact(result, variant.quantity);
    return result;
  }

  public Map<String, Object> toPayload() {
    return Map.of("color", color, "size", size, "quantity", quantity);
  }
}
