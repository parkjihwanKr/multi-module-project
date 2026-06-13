package com.memecommerce.commerce.catalog.port.service;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.commerce.catalog.port.usecase.query.GetEmojiItemSummaryQuery;
import com.memecommerce.common.pagination.PageResult;

public interface CommerceCatalogQueryServiceV1 {
  PageResult<CommerceCatalog> getSummaryPage(GetCommerceCatalogSummaryQuery query);
  PageResult<CommerceCatalog> getEmojiItemSummaryPage(GetEmojiItemSummaryQuery query);
}
