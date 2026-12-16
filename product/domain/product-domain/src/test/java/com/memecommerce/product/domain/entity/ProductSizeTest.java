package com.memecommerce.product.domain.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.memecommerce.product.domain.exception.ProductCustomException;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProductSizeTest {
  @Test
  void shoeSizesPreserveNumericApiCodes() {
    for (int size = 230; size <= 300; size += 5) {
      String code = Integer.toString(size);
      assertEquals(code, ProductSize.from(" " + code + " ").getCode());
    }
    assertEquals(List.of(ProductSize.SHOE_230, ProductSize.SHOE_245),
        ProductSize.fromCodes(List.of("230", "245")));
  }

  @Test
  void clothingAndLegacyAliasRemainSupported() {
    assertEquals(ProductSize.M, ProductSize.from("m"));
    assertEquals(ProductSize.XXL, ProductSize.from("XLL"));
    assertEquals("XXL", ProductSize.from("XXL").getCode());
  }

  @Test
  void unsupportedShoeSizesAreRejected() {
    for (String code : List.of("225", "232", "305")) {
      assertThrows(ProductCustomException.class, () -> ProductSize.from(code));
    }
  }
}
