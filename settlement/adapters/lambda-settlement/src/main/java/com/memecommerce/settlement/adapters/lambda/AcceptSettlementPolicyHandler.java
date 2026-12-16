package com.memecommerce.settlement.adapters.lambda;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.memecommerce.settlement.api.converter.SettlementApiConverter;
import com.memecommerce.settlement.api.dto.SettlementRequestDto.AcceptPolicyDto;
import com.memecommerce.settlement.contract.app.AcceptSettlementPolicyApplicationServiceV1;
import com.memecommerce.settlement.contract.usecase.response.SettlementPolicyAcceptanceResponse;

final class AcceptSettlementPolicyHandler {
  private final AcceptSettlementPolicyApplicationServiceV1 service;

  AcceptSettlementPolicyHandler(AcceptSettlementPolicyApplicationServiceV1 service) {
    this.service = service;
  }

  SettlementPolicyAcceptanceResponse handle(String userId, APIGatewayV2HTTPEvent request) throws JsonProcessingException {
    var dto = SettlementHttpRequest.readBody(request, AcceptPolicyDto.class);
    return service.execute(SettlementApiConverter.toRequest(userId, dto));
  }
}
