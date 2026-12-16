package com.memecommerce.promotion.infra.query.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.export.service.PromotionPlacementOutboundPortV1;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.query.usecase.GetPromotionListQuery;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class PromotionPlacementOutboundPortImplV1 implements PromotionPlacementOutboundPortV1 {
  private final PromotionQueryServiceV1 queryService;

  @Override
  public List<String> getActiveCatalogIds(Placement placement, Instant now) {
    var type = PromotionType.valueOf(placement.name());
    // 만료·품절·필터로 제외될 수 있으므로 다섯 자리보다 많은 후보를 조회한다.
    return queryService.getList(GetPromotionListQuery.of(25, null, type.getCode(),
            PromotionStatus.ACTIVE, now)).stream()
        .filter(promotion -> promotion.getEndAt().isAfter(now))
        .sorted(Comparator.comparing(Promotion::getStartAt).thenComparing(Promotion::getId))
        .map(PromotionPlacementOutboundPortImplV1::catalogId)
        .distinct()
        .toList();
  }

  private static String catalogId(Promotion promotion) {
    String sourceType = switch (promotion.getTargetType()) {
      case EMOJI_PACK -> "EMOJI";
      case MEME_EMOJI_PACK -> "MEME_EMOJI";
      default -> promotion.getTargetType().getCode();
    };
    return sourceType + "#" + promotion.getTargetId();
  }
}
