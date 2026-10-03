package com.memecommerce.product.infra.ddb.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

class ProductOptionsMapperTest {
  @Test
  void readsListsAndLegacyScalarOptions() {
    Product product =
        ProductItemMapper.toDomain(
            Map.of(
                "id", AttributeValue.fromS("product-1"),
                "color", ProductItemMapper.stringListAttr(List.of("BLACK", "WHITE")),
                "size", ProductItemMapper.stringListAttr(List.of("S", "M", "L"))));
    assertEquals(List.of(ProductColor.BLACK, ProductColor.WHITE), product.getColor());
    assertEquals(List.of(ProductSize.S, ProductSize.M, ProductSize.L), product.getSize());

    Product legacy =
        ProductItemMapper.toDomain(
            Map.of(
                "id",
                AttributeValue.fromS("legacy"),
                "color",
                AttributeValue.fromS("BLACK"),
                "size",
                AttributeValue.fromS("M")));
    assertEquals(List.of(ProductColor.BLACK), legacy.getColor());
    assertEquals(List.of(ProductSize.M), legacy.getSize());
  }

  @Test
  void copiesOptionsWithoutAnEntryCountLimit() {
    List<ProductColor> colors =
        new ArrayList<>(java.util.Collections.nCopies(100, ProductColor.BLACK));
    Product product = Product.builder().color(colors).size(List.of()).build();
    colors.clear();
    assertEquals(100, product.getColor().size());
    assertThrows(UnsupportedOperationException.class, () -> product.getColor().clear());
    assertEquals(List.of(), product.getSize());
  }
}
