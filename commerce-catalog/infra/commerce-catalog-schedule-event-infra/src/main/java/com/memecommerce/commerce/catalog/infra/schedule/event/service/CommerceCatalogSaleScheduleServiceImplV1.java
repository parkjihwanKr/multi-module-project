package com.memecommerce.commerce.catalog.infra.schedule.event.service;

import com.memecommerce.commerce.catalog.infra.schedule.event.repository.CommerceCatalogSaleScheduleDdbAdapterV1;
import com.memecommerce.commerce.catalog.infra.schedule.event.usecase.command.PatchCommerceCatalogSaleStatusCommand;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CommerceCatalogSaleScheduleServiceImplV1
    implements CommerceCatalogSaleScheduleServiceV1 {
  private final CommerceCatalogSaleScheduleDdbAdapterV1 ddbAdapter;
  private final Clock clock;

  @Override
  public void patchOnSaleStatus(PatchCommerceCatalogSaleStatusCommand command) {
    Objects.requireNonNull(command);

    ddbAdapter.patchOnSaleStatus(command, Instant.now(clock));
  }

  @Override
  public void patchSaleEndedStatus(PatchCommerceCatalogSaleStatusCommand command) {
    Objects.requireNonNull(command);

    ddbAdapter.patchSaleEndedStatus(command, Instant.now(clock));
  }

  @Override
  public void patchDeletedStatus(PatchCommerceCatalogSaleStatusCommand command) {
    Objects.requireNonNull(command);
    ddbAdapter.patchDeletedStatus(command, Instant.now(clock));
  }
}
