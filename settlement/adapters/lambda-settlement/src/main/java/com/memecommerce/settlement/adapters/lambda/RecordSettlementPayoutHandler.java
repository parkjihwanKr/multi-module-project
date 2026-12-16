package com.memecommerce.settlement.adapters.lambda;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.memecommerce.settlement.api.converter.SettlementApiConverter;
import com.memecommerce.settlement.api.dto.SettlementRequestDto.RecordPayoutDto;
import com.memecommerce.settlement.contract.app.RecordSettlementPayoutApplicationServiceV1;
import com.memecommerce.settlement.contract.usecase.response.RecordSettlementPayoutResponse;

final class RecordSettlementPayoutHandler {
  private final RecordSettlementPayoutApplicationServiceV1 service;

  RecordSettlementPayoutHandler(RecordSettlementPayoutApplicationServiceV1 service) {
    this.service = service;
  }

  RecordSettlementPayoutResponse handle(String userId, APIGatewayV2HTTPEvent request) throws JsonProcessingException {
    var dto = SettlementHttpRequest.readBody(request, RecordPayoutDto.class);
    return service.execute(SettlementApiConverter.toRequest(userId, dto));
  }
}
