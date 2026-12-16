package com.memecommerce.commerce.catalog.infra.schedule.event.service;

import com.memecommerce.commerce.catalog.infra.schedule.event.usecase.command.PatchCommerceCatalogSaleStatusCommand;

public interface CommerceCatalogSaleScheduleServiceV1 {
  void patchOnSaleStatus(PatchCommerceCatalogSaleStatusCommand command);
  void patchSaleEndedStatus(PatchCommerceCatalogSaleStatusCommand command);
  void patchDeletedStatus(PatchCommerceCatalogSaleStatusCommand command);
}
