package com.memecommerce.promotion.port.export.service;

import java.time.Instant;
import java.util.List;

@FunctionalInterface
public interface PromotionPlacementOutboundPortV1 {
  int PLACEMENT_LIMIT = 5;

  enum Placement {
    CATEGORY_FEATURED,
    SEARCH_BOOST
  }

  List<String> getActiveCatalogIds(Placement placement, Instant now);
}
