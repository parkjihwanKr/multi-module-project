package com.memecommerce.emoji.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class PatchEmojiApplicationServiceImplV1Test {

  private static final Instant NOW = Instant.parse("2026-09-09T10:56:37Z");

  @Test
  void resolveApproveStatus_returnsOnSaleWhenApprovalIsWithinSaleWindow() {
    EmojiPackStatus status = PatchEmojiApplicationServiceImplV1.resolveApproveStatus(
        List.of(),
        Instant.parse("2026-09-09T00:00:00Z"),
        Instant.parse("2026-09-09T23:59:59Z"),
        NOW);

    assertEquals(EmojiPackStatus.ON_SALE, status);
  }

  @Test
  void resolveApproveStatus_returnsComingSoonBeforeSaleStart() {
    EmojiPackStatus status = PatchEmojiApplicationServiceImplV1.resolveApproveStatus(
        List.of(),
        Instant.parse("2026-09-10T00:00:00Z"),
        Instant.parse("2026-09-10T23:59:59Z"),
        NOW);

    assertEquals(EmojiPackStatus.COMING_SOON, status);
  }
}
