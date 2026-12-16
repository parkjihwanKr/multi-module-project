package com.memecommerce.product.infra.export.validator;

import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.port.export.usecase.command.ProductVariantStockCommand;
import com.memecommerce.product.port.export.usecase.command.ProductOptionSelection;
import java.util.List;

public class ProductOutboundValidator {
  public void validateCategory(String category) {
    ProductCategory.from(category);
  }

  public void validateVariants(
      List<ProductVariantStockCommand> variants,
      List<String> color,
      List<String> size,
      Long quantity) {
    requireNonNull("variants", variants);
    ProductVariantStockCommand.fromPayload(
        variants.stream().map(ProductVariantStockCommand::toPayload).toList(),
        color,
        size,
        quantity);
    for (ProductVariantStockCommand variant : variants) {
      ProductColor.from(variant.getColor());
      ProductSize.from(variant.getSize());
    }
  }

  public void validateOptions(List<String> color, List<String> size) {
    ProductColor.fromCodes(color);
    ProductSize.fromCodes(size);
  }

  public void validateOptions(String category, List<String> color, List<String> size) {
    var selection = ProductOptionSelection.of(category, color, size);
    if (!selection.getColors().equals(color) || !selection.getSizes().equals(size))
      throw ProductCustomException.invalidArgument("상품 옵션은 카테고리 정책에 맞게 정규화해야 합니다.");
  }

  public void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }

  public void validateSub(String sub) {
    requireNonNull("sub", sub);
  }

  public void requireNonNull(String fieldName, Object value) {
    if (value == null) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }
}
