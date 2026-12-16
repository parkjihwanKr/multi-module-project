package com.memecommerce.commerce.catalog.port.consumer.event.usecase.command;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ContentTextBoundaryTest {
  @Test
  void createBoundaryRejectsUnlistedTitleSymbolsAndProfanity() {
    for (String name : new String[] {"<script>", "제목%", "제목\n", "씨-발"}) {
      var error = assertThrows(IllegalArgumentException.class, () -> create(name, "정상 설명"));
      assertTrue(error.getMessage().contains("사용할 수") || error.getMessage().contains("비속어"), error.getMessage());
    }
  }

  @Test
  void createBoundaryRejectsUnlistedDescriptionSymbolsAndProfanity() {
    for (String description : new String[] {"<script>", "설명.", "설명\t", "병_신"}) {
      var error = assertThrows(IllegalArgumentException.class, () -> create("정상 이름", description));
      assertTrue(error.getMessage().contains("사용할 수") || error.getMessage().contains("비속어"), error.getMessage());
    }
  }

  private void create(String name, String description) {
    CommerceCatalogCommand.builder().name(name).description(description).build();
  }
}
