package com.memecommerce.commerce.catalog.infra.export.service;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.infra.export.repository.CommerceCatalogDdbOutboundAdapterV1;
import com.memecommerce.commerce.catalog.port.export.service.CommerceCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetCommerceCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.CommerceCatalogSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogQueryOutboundPortImplV1 implements CommerceCatalogQueryOutboundPortV1 {

  private final CommerceCatalogDdbOutboundAdapterV1 adapter;

  @Override
  public CommerceCatalogSnapshot getSnapshotByTarget(GetCommerceCatalogQuery query){
    CommerceCatalog catalog = adapter.findByTarget(query.getTargetId(), query.getTargetType());
    return CommerceCatalogSnapshot.from(catalog);
  }
}
