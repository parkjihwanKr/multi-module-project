package com.memecommerce.emoji.port.usecase.request;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ContentTextBoundaryTest {
  @Test
  void patchBoundaryRejectsUnlistedTitleSymbolsAndProfanity() {
    for (String name : new String[] {"<script>", "제목%", "제목\n", "씨-발"}) {
      var error = assertThrows(IllegalArgumentException.class, () -> patch(name, "정상 설명"));
      assertTrue(error.getMessage().contains("사용할 수") || error.getMessage().contains("비속어"), error.getMessage());
    }
  }

  @Test
  void patchBoundaryRejectsUnlistedDescriptionSymbolsAndProfanity() {
    for (String description : new String[] {"<script>", "설명#", "설명\t", "병_신"}) {
      var error = assertThrows(IllegalArgumentException.class, () -> patch("정상 이름", description));
      assertTrue(error.getMessage().contains("사용할 수") || error.getMessage().contains("비속어"), error.getMessage());
    }
  }

  private void patch(String name, String description) {
    PatchEmojiPackRequest.builder().sub("artist").emojiPackId("emoji-pack").name(name).description(description).build();
  }
}
