package com.memecommerce.commerce.catalog.outbox.infra.export;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogOutboxOutboundPortImplV1 implements
    CommerceCatalogOutboxOutboundPortV1 {

  private final ObjectMapper OM;

  @Override
  public String serialize(SerializeProductCatalogCommand payload) {
    try {
      return OM.writeValueAsString(payload);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException(
          "ProductCatalogPayload 직렬화에 실패했습니다.", e);
    }
  }
}
