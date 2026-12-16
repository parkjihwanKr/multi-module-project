package com.memecommerce.commerce.catalog.app.search.policy;

import static org.junit.jupiter.api.Assertions.*;

import com.memecommerce.common.domain.catalog.CatalogSearchText;
import org.junit.jupiter.api.Test;

class CatalogTitleSimilarityPolicyTest {

  private final CatalogTitleSimilarityPolicy policy = new CatalogTitleSimilarityPolicy(.25);

  @Test
  void normalizesUnicodeCaseWhitespaceAndPunctuationWithoutChangingStoredNames() {
    assertEquals(CatalogSearchText.nameKey("ＣＡＴ 키링-12"), CatalogSearchText.nameKey("cat키링12"));
    assertEquals(3, policy.compare("ＣＡＴ 키링-12", "cat키링12").getPriority());
  }

  @Test
  void ranksAllWordsBeforePartialNgramOverlapAndRejectsUnrelatedNames() {
    assertEquals(2, policy.compare("고양이 키링", "고양이 아크릴 키링").getPriority());
    assertEquals(1, policy.compare("고양이 키링", "고양이 인형").getPriority());
    assertFalse(policy.compare("고양이 키링", "강아지 사료").isAccepted());
  }

  @Test
  void productNumbersMustMatchInsteadOfPassingThroughSharedTitleCharacters() {
    assertFalse(policy.compare("상품#2", "상품#1").isAccepted());
    assertFalse(policy.compare("상품2", "상품#20").isAccepted());
    assertFalse(policy.compare("키링 12", "키링 13").isAccepted());
    assertTrue(policy.compare("상품#2", "귀여운 상품#2").isAccepted());
    assertTrue(policy.compare("상품", "상품#1").isAccepted());
    assertTrue(policy.compare("상품", "상품#2").isAccepted());
    assertTrue(policy.compare("KB-1", "이모지-KB-01").isAccepted());
    assertTrue(policy.compare("KB-01", "이모지-KB-1").isAccepted());
    assertFalse(policy.compare("KB-1", "이모지-KB-10").isAccepted());
    assertEquals(3, policy.compare("이모지-KB-01", "이모지-KB-01").getPriority());
  }

  @Test
  void shortQueriesRequireActualContainmentAndEmptyTextNeverMatches() {
    assertTrue(policy.compare("컵", "머그컵").isAccepted());
    assertFalse(policy.compare("컵", "키링").isAccepted());
    assertFalse(policy.compare("!!!", "키링").isAccepted());
    assertThrows(IllegalArgumentException.class, () -> new CatalogTitleSimilarityPolicy(0));
  }
}
