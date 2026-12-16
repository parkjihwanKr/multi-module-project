package com.memecommerce.common.contract;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ContentTextAssertTest {
  @Test
  void acceptsEveryTitleSymbolAndPreservesOriginalUnicodeText() {
    for (String value : new String[] {"고양이 티셔츠 (화이트), [세트]-_ / 2", "한글 English 日本語 123", "e\u0301"}) {
      assertSame(value, ContentTextAssert.requireTitle("이름", value));
    }
    assertNull(ContentTextAssert.requireTitle("이름", null));
    assertEquals("", ContentTextAssert.requireDescription("설명", ""));
  }

  @Test
  void onlyDescriptionsAllowSentencePunctuationNewlinesTemperatureAndPercent() {
    String description = "이모지-1 (테스트), 설명입니다. 좋아요! 면 100%\n30°C 이하\r\n-5℃ / 86℉";
    assertSame(description, ContentTextAssert.requireDescription("설명", description));
    for (String extra : new String[] {".", "!", "\n", "\r", "%", "°", "℃", "℉"}) {
      assertThrows(IllegalArgumentException.class, () -> ContentTextAssert.requireTitle("제목", "제목" + extra));
    }
  }

  @Test
  void rejectsUnlistedSymbolsInjectionMarkupAndInvisibleCharacters() {
    for (String value : new String[] {"a+b", "name#", "a:b", "a;b", "a&b", "a=b",
        "<script>alert(1)</script>", "' OR 1=1 --", "a\"b", "a\\b", "a\tb",
        "a\u0000b", "a\u200bb", "a\u200db", "a\ufeffb", "a\ufe0fb", "\u3164", "상품🐱", "＜script＞", "name\u00a0text"}) {
      assertThrows(IllegalArgumentException.class, () -> ContentTextAssert.requireTitle("이름", value), value);
      assertThrows(IllegalArgumentException.class, () -> ContentTextAssert.requireDescription("설명", value), value);
    }
  }

  @Test
  void acceptsDescriptionFromFailedEmojiCatalogOutboxWithoutChangingIt() {
    String description = "이모지-1 테스트 설명입니다.";
    assertSame(description, ContentTextAssert.requireDescription("설명", description));
  }

  @Test
  void rejectsProfanityIncludingAllowedSeparatorAndLeetEvasions() {
    for (String value : new String[] {"씨발", "씨-발", "병_신", "개/새끼", "ㅅㅂ", "F U C K", "f00bar", "sh1t"}) {
      var error = assertThrows(IllegalArgumentException.class, () -> ContentTextAssert.requireTitle("이름", value));
      assertTrue(error.getMessage().contains("비속어"), value);
      assertThrows(IllegalArgumentException.class, () -> ContentTextAssert.requireDescription("설명", value));
    }
  }
}
