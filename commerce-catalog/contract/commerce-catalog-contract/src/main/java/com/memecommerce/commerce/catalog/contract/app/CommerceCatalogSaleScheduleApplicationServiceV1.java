package com.memecommerce.commerce.catalog.contract.app;

import com.memecommerce.commerce.catalog.contract.usecase.request.ProcessCommerceCatalogSaleScheduleRequest;

public interface CommerceCatalogSaleScheduleApplicationServiceV1 {
  void process(ProcessCommerceCatalogSaleScheduleRequest request);
}
