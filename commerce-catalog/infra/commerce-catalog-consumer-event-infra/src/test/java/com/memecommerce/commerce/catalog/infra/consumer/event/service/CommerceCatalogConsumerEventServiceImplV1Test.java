package com.memecommerce.commerce.catalog.infra.consumer.event.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.CommerceCatalogCommand;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class CommerceCatalogConsumerEventServiceImplV1Test {

  @Test
  void approvedEmojiWithinSaleWindowProjectsOnSale() {
    CommerceCatalogCommand resolved =
        CommerceCatalogConsumerEventServiceImplV1.resolveApprovedStatus(
            emojiCommand("2026-09-09T00:00:00Z", "2026-09-09T23:59:59Z"),
            Instant.parse("2026-09-09T10:56:37Z"));

    assertEquals("ON_SALE", resolved.getStatus());
    assertEquals("ON_SALE", resolved.getSourceStatus());
  }

  @Test
  void approvedEmojiBeforeSaleWindowProjectsComingSoon() {
    CommerceCatalogCommand resolved =
        CommerceCatalogConsumerEventServiceImplV1.resolveApprovedStatus(
            emojiCommand("2026-09-10T00:00:00Z", "2026-09-10T23:59:59Z"),
            Instant.parse("2026-09-09T10:56:37Z"));

    assertEquals("COMING_SOON", resolved.getStatus());
    assertEquals("COMING_SOON", resolved.getSourceStatus());
  }

  @Test
  void paymentConfirmedMemeEmojiWithinSaleWindowUsesOnSaleForSourceStatusIndex() {
    CommerceCatalogCommand paymentConfirmed = emojiCommand(
        "2026-09-09T00:00:00Z", "2026-09-09T23:59:59Z").toBuilder()
        .sourceType("MEME_EMOJI")
        .status("PAYMENT_CONFIRMED")
        .sourceStatus("PAYMENT_CONFIRMED")
        .build();

    CommerceCatalogCommand resolved =
        CommerceCatalogConsumerEventServiceImplV1.resolveApprovedStatus(
            paymentConfirmed, Instant.parse("2026-09-09T10:56:37Z"));

    assertEquals("ON_SALE", resolved.getStatus());
    assertEquals("ON_SALE", resolved.getSourceStatus());
  }

  private static CommerceCatalogCommand emojiCommand(String saleStartAt, String saleEndAt) {
    return CommerceCatalogCommand.of(
        "emoji-1", "EMOJI", "EMOJI_ITEM", "이모지", "설명", "100", "DIGITAL",
        null, null, List.of(), false, "owner-1", "판매자", "cover.png", List.of("DAILY"),
        true, 0L, "COMING_SOON", "2026-09-09T00:00:00Z", "2026-09-09T10:56:37Z",
        saleStartAt, saleEndAt, List.of("cover.png"));
  }
}
