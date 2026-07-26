package com.memecommerce.commerce.catalog.port.export.service;

import com.memecommerce.commerce.catalog.port.export.usecase.query.GetCommerceCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.CommerceCatalogSnapshot;

public interface CommerceCatalogQueryOutboundPortV1 {
  CommerceCatalogSnapshot getSnapshotByTarget(GetCommerceCatalogQuery query);
}
