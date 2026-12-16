package com.memecommerce.product.domain.policy;

import static org.junit.jupiter.api.Assertions.*;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.product.domain.exception.ProductCustomException;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProductOptionPolicyTest {
  @Test void everyRegistrationCategoryHasPolicyAndImmutableLists() {
    for (var category : ProductCategory.detailCategories()) {
      var policy = ProductOptionPolicy.forCategory(category);
      assertNotNull(policy);
      assertThrows(UnsupportedOperationException.class, () -> policy.getAllowedSizes().add(ProductSize.M));
    }
  }
  @Test void unusedOptionsHaveDistinctInventoryCodes() {
    var book = ProductOptionPolicy.forCategory(ProductCategory.BOOK).normalize(List.of(), List.of());
    assertEquals(List.of("DEFAULT"), book.colors());
    assertEquals(List.of("ONE_SIZE"), book.sizes());
    assertEquals(List.of("RED"), ProductOptionPolicy.forCategory(ProductCategory.BOOK)
        .normalize(List.of("RED"), List.of()).colors());
  }
  @Test void requiredSizesAndCategoryMismatchAreRejected() {
    for (var category : List.of(ProductCategory.TOP, ProductCategory.HOODIE, ProductCategory.OUTER,
        ProductCategory.BOTTOM, ProductCategory.SHOES)) {
      assertThrows(ProductCustomException.class, () -> ProductOptionPolicy.forCategory(category).normalize(List.of(), List.of()));
    }
    assertThrows(ProductCustomException.class, () -> ProductOptionPolicy.forCategory(ProductCategory.SHOES).normalize(List.of("BLACK"), List.of("M")));
    assertThrows(ProductCustomException.class, () -> ProductOptionPolicy.forCategory(ProductCategory.BOOK).normalize(List.of(), List.of("M")));
    assertThrows(ProductCustomException.class, () -> ProductOptionPolicy.forCategory(ProductCategory.ELECTRONICS).normalize(List.of(), List.of("A4")));
  }
  @Test void categorySpecificMeasuredSizesAreSupported() {
    for (var entry : java.util.Map.of(
        ProductCategory.BOTTOM, "WAIST_28_IN", ProductCategory.ACCESSORY, "RING_12",
        ProductCategory.BAG, "DIMENSIONS_300X200_MM", ProductCategory.FURNITURE, "DIMENSIONS_1200X600X750_MM",
        ProductCategory.TOY, "DIMENSIONS_100X80X60_MM", ProductCategory.STATIONERY, "A5").entrySet()) {
      assertEquals(List.of(entry.getValue()), ProductOptionPolicy.forCategory(entry.getKey())
          .normalize(List.of(), List.of(entry.getValue())).sizes());
    }
    assertEquals(List.of("LENGTH_45_CM"), ProductOptionPolicy.forCategory(ProductCategory.ACCESSORY)
        .normalize(List.of(), List.of("LENGTH_45_CM")).sizes());
    assertEquals(List.of("XS", "FREE"), ProductOptionPolicy.forCategory(ProductCategory.TOP)
        .normalize(List.of(), List.of("XS", "FREE")).sizes());
    assertEquals(List.of("230", "300"), ProductOptionPolicy.forCategory(ProductCategory.SHOES)
        .normalize(List.of(), List.of("230", "300")).sizes());
  }
  @Test void defaultMixesDuplicateOptionsAndMixedWaistFormatsAreRejected() {
    var top = ProductOptionPolicy.forCategory(ProductCategory.TOP);
    assertThrows(ProductCustomException.class, () -> top.normalize(List.of("DEFAULT", "BLACK"), List.of("M")));
    assertThrows(ProductCustomException.class, () -> top.normalize(List.of("BLACK", "BLACK"), List.of("M")));
    assertThrows(ProductCustomException.class, () -> ProductOptionPolicy.forCategory(ProductCategory.BOTTOM)
        .normalize(List.of(), List.of("M", "WAIST_28_IN")));
    assertThrows(ProductCustomException.class, () -> ProductOptionPolicy.forCategory(ProductCategory.TOY)
        .normalize(List.of(), List.of("ONE_SIZE", "DIMENSIONS_10X20_MM")));
  }
  @Test void malformedMeasuredSizesAreRejected() {
    for (String size : List.of("WAIST_23_IN", "RING_31", "LENGTH_0_CM", "DIMENSIONS_0X20_MM", "DIMENSIONS_10.5X20_MM", "DIMENSIONS_10000X20_MM"))
      assertThrows(ProductCustomException.class, () -> ProductSize.from(size));
  }

  @Test void legacyCategoriesKeepExistingMixedFormats() {
    assertEquals(List.of("M", "WAIST_28_IN"), ProductOptionPolicy.forCategory(ProductCategory.GOODS)
        .normalize(List.of("BLACK"), List.of("M", "WAIST_28_IN")).sizes());
  }
}
