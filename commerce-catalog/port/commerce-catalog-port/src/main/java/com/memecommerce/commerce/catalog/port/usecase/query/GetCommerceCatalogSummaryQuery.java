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
  private final List<CommerceCatalogStatus> statuses;
  private final CommerceCatalogCategory category;
  private final List<CatalogTag> tags;
  private final boolean mine;
  private final String sub;

  @Builder(toBuilder = true)
  public GetCommerceCatalogSummaryQuery(
      PageRequest pageRequest,
      CommerceCatalogType type,
      CommerceCatalogStatus status,
      List<CommerceCatalogStatus> statuses,
      CommerceCatalogCategory category,
      List<CatalogTag> tags,
      boolean mine,
      String sub
  ) {
    this.pageRequest = pageRequest;
    this.type = type;
    this.status = status;
    this.statuses = statuses == null || statuses.isEmpty()
        ? (status == null ? List.of(CommerceCatalogStatus.ON_SALE) : List.of(status))
        : List.copyOf(statuses);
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
        .statuses(request.getStatuses())
        .category(request.getCategory())
        .tags(request.getTags())
        .mine(request.isMine())
        .sub(request.getSub())
        .build();
  }
}
