package com.memecommerce.common.domain.catalog;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class CatalogTagTest {
  @Test
  void moodSelectionExcludesProductTypesUsageAndMerchandising() {
    var tags = CatalogTag.moodTags();
    assertTrue(tags.containsAll(List.of(CatalogTag.CUTE, CatalogTag.CALM, CatalogTag.VINTAGE)));
    for (var tag : List.of(CatalogTag.SHOES, CatalogTag.TOP, CatalogTag.GIFT,
        CatalogTag.DAILY, CatalogTag.NEW, CatalogTag.POPULAR, CatalogTag.DIGITAL)) {
      assertFalse(tags.contains(tag));
    }
    assertEquals(30, tags.size());
  }

  @Test
  void digitalRemainsAcceptedAsSystemTag() {
    assertEquals(CatalogTag.DIGITAL, CatalogTag.fromCode(" digital "));
    assertTrue(CatalogTag.DIGITAL.isSystemTag());
    assertFalse(CatalogTag.DIGITAL.isMoodTag());
    assertFalse(CatalogTag.DIGITAL.isLegacyTag());
    assertEquals(List.of(CatalogTag.DIGITAL, CatalogTag.CUTE),
        CatalogTag.listOf(List.of("DIGITAL", "CUTE")));
  }

  @Test
  void allOldTagCodesStillRoundTripAndLegacyListsAreNotFiltered() {
    for (var tag : CatalogTag.values()) {
      assertEquals(tag, CatalogTag.fromCode(tag.getCode()));
    }
    assertEquals(List.of(CatalogTag.SHOES, CatalogTag.NEW, CatalogTag.DAILY),
        CatalogTag.listOf(List.of("SHOES", "NEW", "DAILY", "SHOES")));
    assertEquals(CatalogTag.Kind.LEGACY_PRODUCT_TYPE, CatalogTag.SHOES.getKind());
    assertEquals(CatalogTag.Kind.LEGACY_MERCHANDISING, CatalogTag.NEW.getKind());
  }
}
