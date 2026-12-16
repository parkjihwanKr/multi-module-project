package com.memecommerce.commerce.catalog.app.search;

import static org.junit.jupiter.api.Assertions.*;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import java.util.List;
import org.junit.jupiter.api.Test;

class CatalogSearchSourceOptionsTest {
  @Test void optionsWithoutTypeResolveToProduct() {
    var command = SearchCatalogsRequest.builder().title("고양이 선물").colors(List.of("BLACK")).sizes(List.of("M")).build();
    assertEquals("PRODUCT", command.getSourceType());
  }
  @Test void digitalTypesRejectProductOptions() {
    for (String type : List.of("EMOJI", "MEME_EMOJI", "EMOJI_ITEM")) {
      assertThrows(IllegalArgumentException.class, () -> SearchCatalogsRequest.builder().title("고양이").sourceType(type).colors(List.of("BLACK")).build());
      assertThrows(IllegalArgumentException.class, () -> SearchCatalogsRequest.builder().title("고양이").sourceType(type).sizes(List.of("M")).build());
      assertEquals(type, SearchCatalogsRequest.builder().title("고양이").sourceType(type).build().getSourceType());
    }
  }
  @Test void unspecifiedTypeWithoutOptionsStillSearchesAllTypes() {
    assertEquals("", SearchCatalogsRequest.builder().title("고양이").build().getSourceType());
  }
}
