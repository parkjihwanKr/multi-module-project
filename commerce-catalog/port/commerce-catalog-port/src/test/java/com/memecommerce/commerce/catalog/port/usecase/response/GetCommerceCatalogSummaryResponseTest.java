package com.memecommerce.commerce.catalog.port.usecase.response;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.List;
import com.memecommerce.common.domain.catalog.CatalogTag;
import org.junit.jupiter.api.Test;

class GetCommerceCatalogSummaryResponseTest {

  @Test
  void exposesTargetSalePeriodForPromotionRegistration() {
    CommerceCatalog catalog = CommerceCatalog.builder()
        .id("PRODUCT#product-1")
        .sourceId("product-1")
        .sourceType(CommerceCatalogSourceType.PRODUCT)
        .catalogType(CommerceCatalogType.PRODUCT)
        .status(CommerceCatalogStatus.ON_SALE)
        .name("판매 상품")
        .price(new BigDecimal("12900"))
        .tags(List.of(CatalogTag.CUTE, CatalogTag.CALM))
        .category("FASHION")
        .colorCodes(List.of("BLACK", "WHITE"))
        .saleStartAt(Instant.parse("2026-09-21T00:00:00Z"))
        .saleEndAt(Instant.parse("2026-09-30T23:59:59Z"))
        .build();

    GetCommerceCatalogSummaryResponse response = GetCommerceCatalogSummaryResponse.from(catalog);

    assertEquals("2026-09-21T00:00:00Z", response.getTargetSaleStartAt());
    assertEquals("2026-09-30T23:59:59Z", response.getTargetSaleEndAt());
    assertEquals("12900", response.getPrice());
    assertEquals(List.of("CUTE", "CALM"), response.getTags());
    assertEquals("FASHION", response.getCategories());
    assertEquals(List.of("BLACK", "WHITE"), response.getColor());
  }
}
