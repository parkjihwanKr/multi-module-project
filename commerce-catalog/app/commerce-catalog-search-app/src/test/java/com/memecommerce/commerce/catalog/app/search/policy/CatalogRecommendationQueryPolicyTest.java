package com.memecommerce.commerce.catalog.app.search.policy;

import static org.junit.jupiter.api.Assertions.*;

import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CatalogRecommendationQueryPolicyTest {
  @ParameterizedTest
  @ValueSource(strings = {"큐트한", "큐트", "cute", "귀여운"})
  void resolvesCuteEmojiRecommendation(String adjective) {
    var result = CatalogRecommendationQueryPolicy.resolve(
        SearchCatalogsRequest.builder().title(adjective + " 이모지 하나 추천해줘").limit(5).build());
    assertEquals("귀여운 이모지 하나 추천해줘", result.getTitle());
    assertEquals(List.of(CatalogTag.CUTE), result.getTags());
    assertEquals("EMOJI", result.getSourceType());
    assertEquals(5, result.getLimit());
  }

  @Test
  void resolvesRomanticAndDistinguishesMemeEmoji() {
    var result = CatalogRecommendationQueryPolicy.resolve(
        SearchCatalogsRequest.builder().title("로맨틱한 밈 이모지 추천해주세요").build());
    assertEquals(List.of(CatalogTag.ROMANTIC), result.getTags());
    assertEquals("MEME_EMOJI", result.getSourceType());
  }

  @Test
  void explicitFiltersTakePrecedence() {
    var result = CatalogRecommendationQueryPolicy.resolve(SearchCatalogsRequest.builder()
        .title("큐트한 이모지 추천").sourceType("PRODUCT").tags(List.of(CatalogTag.LOVELY)).build());
    assertEquals("PRODUCT", result.getSourceType());
    assertEquals(List.of(CatalogTag.LOVELY), result.getTags());
  }

  @Test
  void doesNotTurnNegationOrProductNameSubstringIntoPositiveFilters() {
    for (String query : List.of("귀여운 이모지 말고 다른 것 추천", "안 귀여운 이모지", "큐트한정판 추천")) {
      var result = CatalogRecommendationQueryPolicy.resolve(
          SearchCatalogsRequest.builder().title(query).build());
      assertTrue(result.getTags().isEmpty());
      assertEquals("", result.getSourceType());
    }
  }
}
