package com.memecommerce.product.domain.entity;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProductCategoryTest {
  @Test
  void acceptsDetailCategoryCodesAndKoreanLabels() {
    for (var category : List.of(ProductCategory.SHOES, ProductCategory.TOP,
        ProductCategory.BOTTOM, ProductCategory.OUTER, ProductCategory.HOODIE, ProductCategory.BAG)) {
      assertEquals(category, ProductCategory.from(category.getCode().toLowerCase()));
      assertEquals(category, ProductCategory.from(category.getLabel()));
      assertTrue(ProductCategory.detailCategories().contains(category));
    }
  }

  @Test
  void oldCategoryCodesAndLabelsRemainReadable() {
    for (var category : ProductCategory.values()) {
      assertEquals(category, ProductCategory.from(category.getCode()));
      assertEquals(category, ProductCategory.from(category.getLabel()));
    }
    assertNull(ProductCategory.from(null));
    assertEquals(ProductCategory.ALL, ProductCategory.from(" "));
    assertFalse(ProductCategory.detailCategories().contains(ProductCategory.ALL));
    assertFalse(ProductCategory.detailCategories().contains(ProductCategory.GIFT));
    assertFalse(ProductCategory.detailCategories().contains(ProductCategory.FASHION));
  }

  @Test
  void jsonCodesRemainStableWithoutAddingHierarchy() throws Exception {
    var mapper = new ObjectMapper();
    assertEquals("\"SHOES\"", mapper.writeValueAsString(ProductCategory.SHOES));
    assertEquals("\"GOODS\"", mapper.writeValueAsString(ProductCategory.GOODS));
    assertEquals(ProductCategory.SHOES, mapper.readValue("\"SHOES\"", ProductCategory.class));
    assertEquals("\"DIGITAL\"", mapper.writeValueAsString(CatalogTag.DIGITAL));
  }
}
