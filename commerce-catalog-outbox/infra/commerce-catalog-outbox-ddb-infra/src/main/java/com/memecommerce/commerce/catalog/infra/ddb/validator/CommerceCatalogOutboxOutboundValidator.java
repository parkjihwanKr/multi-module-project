package com.memecommerce.commerce.catalog.infra.ddb.validator;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogOutboxCustomException;
import com.memecommerce.commerce.catalog.outbox.domain.exception.CommerceCatalogOutboxExceptionCode;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.CreateCommerceCatalogOutboxCommand;
import java.time.Instant;

public class CommerceCatalogOutboxOutboundValidator {
  public void validateCreate(CreateCommerceCatalogOutboxCommand command, Instant now){
    if (command == null)
      throw new CommerceCatalogOutboxCustomException(
          CommerceCatalogOutboxExceptionCode.REQUIRE_FILED, "command");
    if (now == null)
      throw new CommerceCatalogOutboxCustomException(
          CommerceCatalogOutboxExceptionCode.REQUIRE_FILED, "now");
    requireNonBlank("outboxId", command.getOutboxId());
    requireNonBlank("sourceDomain", command.getSourceDomain());
    requireNonBlank("sourceId", command.getSourceId());
    requireNonBlank("sourceEventType", command.getSourceEventType());
    requireNonBlank("payloadJson", command.getPayloadJson());
  }

  private static void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new CommerceCatalogOutboxCustomException(
          CommerceCatalogOutboxExceptionCode.REQUIRE_FILED, fieldName);
    }
  }
}
