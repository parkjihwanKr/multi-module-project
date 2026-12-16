package com.memecommerce.commerce.catalog.domain.factory;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class CommerceCatalogFactory {

  private CommerceCatalogFactory() {
  }

  public static CommerceCatalog of(
      CommerceCatalogSourceType sourceType,
      String sourceId,
      CommerceCatalogType catalogType,
      String status,
      String name,
      String description,
      String thumbnailImageKey,
      BigDecimal price,
      List<CatalogTag> tags,
      boolean searchable,
      Long viewCount,
      Instant now) {

    return CommerceCatalog.builder()
        .id(CommerceCatalog.idOf(sourceType, sourceId))
        .sourceId(sourceId)
        .sourceType(sourceType)
        .catalogType(catalogType)
        .status(status)
        .name(name)
        .description(description)
        .thumbnailImageKey(thumbnailImageKey)
        .price(price)
        .tags(tags)
        .viewCount(0L)
        .searchable(searchable)
        .createdAt(now)
        .updatedAt(now)
        .viewCount(viewCount)
        .build();
  }
}
