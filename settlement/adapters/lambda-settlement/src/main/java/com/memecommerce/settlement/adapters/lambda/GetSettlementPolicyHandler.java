package com.memecommerce.settlement.adapters.lambda;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.settlement.contract.app.GetSettlementPolicyApplicationServiceV1;
import com.memecommerce.settlement.contract.usecase.request.GetSettlementPolicyRequest;
import com.memecommerce.settlement.contract.usecase.response.SettlementPolicyResponse;

final class GetSettlementPolicyHandler {
  private final GetSettlementPolicyApplicationServiceV1 service;

  GetSettlementPolicyHandler(GetSettlementPolicyApplicationServiceV1 service) {
    this.service = service;
  }

  SettlementPolicyResponse handle(String userId, APIGatewayV2HTTPEvent request) {
    return service.execute(new GetSettlementPolicyRequest(userId));
  }
}
