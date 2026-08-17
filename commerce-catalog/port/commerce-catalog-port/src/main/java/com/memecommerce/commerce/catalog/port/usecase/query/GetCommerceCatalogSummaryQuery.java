package com.memecommerce.commerce.catalog.port.usecase.query;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogCategory;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.pagination.PageRequest;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCommerceCatalogSummaryQuery {

  private final PageRequest pageRequest;
  private final CommerceCatalogType type;
  private final CommerceCatalogStatus status;
  private final CommerceCatalogCategory category;
  private final List<CatalogTag> tags;
  private final boolean mine;
  private final String sub;

  @Builder
  public GetCommerceCatalogSummaryQuery(
      PageRequest pageRequest,
      CommerceCatalogType type,
      CommerceCatalogStatus status,
      CommerceCatalogCategory category,
      List<CatalogTag> tags,
      boolean mine,
      String sub
  ) {
    this.pageRequest = pageRequest;
    this.type = type;
    this.status = status;
    this.category = category;
    this.tags = tags;
    this.mine = mine;
    this.sub = sub;
  }

  public static GetCommerceCatalogSummaryQuery from(GetCommerceCatalogSummaryRequest request){
    return GetCommerceCatalogSummaryQuery.builder()
        .pageRequest(request.getPageRequest())
        .type(request.getType())
        .status(request.getStatus())
        .category(request.getCategory())
        .tags(request.getTags())
        .mine(request.isMine())
        .sub(request.getSub())
        .build();
  }
}
