package com.memecommerce.emoji.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.emoji.app.policy.EmojiPolicies;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.port.service.EmojiQueryServiceV1;
import com.memecommerce.emoji.port.usecase.query.GetEmojiSummaryQuery;
import com.memecommerce.emoji.port.usecase.request.GetEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class GetEmojiApplicationServiceImplV1Test {

  @Test
  void incrementsOnlyOnSaleEmojiViewCount() {
    AtomicInteger incrementCalls = new AtomicInteger();
    CommerceMetricCommandOutboundPortV1 metric = (targetType, targetId) -> {
      incrementCalls.incrementAndGet();
      return 8L;
    };

    GetEmojiApplicationServiceImplV1 activeService = service(metric, emoji(EmojiPackStatus.ACTIVE));
    assertEquals(0L, activeService.get(request()).getViewCount());
    assertEquals(0, incrementCalls.get());

    GetEmojiApplicationServiceImplV1 onSaleService = service(metric, emoji(EmojiPackStatus.ON_SALE));
    assertEquals(8L, onSaleService.get(request()).getViewCount());
    assertEquals(1, incrementCalls.get());
  }

  @Test
  void returnsEmojiWhenViewCountIncrementFails() {
    CommerceMetricCommandOutboundPortV1 failingMetric = (targetType, targetId) -> {
      throw new IllegalStateException("metric unavailable");
    };

    GetEmojiApplicationServiceImplV1 service = service(failingMetric, emoji(EmojiPackStatus.ON_SALE));

    assertEquals("emoji-id", service.get(request()).getId());
    assertEquals(0L, service.get(request()).getViewCount());
  }

  private static GetEmojiApplicationServiceImplV1 service(
      CommerceMetricCommandOutboundPortV1 metric, EmojiPack emoji) {
    EmojiPolicies policies = new EmojiPolicies(null, null, null, null, null, null, null) {
      @Override
      public void validateGet(EmojiPack emojiPack, String requesterSub, String requesterRole) {
        // 조회수 정책만 검증한다.
      }
    };
    EmojiQueryServiceV1 queryService = new EmojiQueryServiceV1() {
      @Override
      public EmojiPack getById(String id) {
        return emoji;
      }

      @Override
      public PageResult<GetSummarizedEmojiResult> getSummaryPage(GetEmojiSummaryQuery query) {
        throw new UnsupportedOperationException();
      }
    };
    return new GetEmojiApplicationServiceImplV1(policies, queryService, metric);
  }

  private static GetEmojiPackRequest request() {
    return GetEmojiPackRequest.of("emoji-id", "owner-sub", null);
  }

  private static EmojiPack emoji(EmojiPackStatus status) {
    Instant now = Instant.parse("2026-08-14T00:00:00Z");
    return EmojiPack.builder()
        .id("emoji-id")
        .name("emoji")
        .description("description")
        .status(status)
        .tags(List.of(CatalogTag.DAILY))
        .price(BigDecimal.valueOf(1000L))
        .createdAt(now)
        .updatedAt(now)
        .saleStartAt(now)
        .saleEndAt(now.plusSeconds(3600L))
        .ownerSub("owner-sub")
        .ownerNickname("owner")
        .build();
  }
}
