package com.memecommerce.settlement.adapters.lambda;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.settlement.api.converter.SettlementApiConverter;
import com.memecommerce.settlement.contract.app.GetSettlementPageApplicationServiceV1;
import com.memecommerce.settlement.contract.usecase.response.SettlementPageResponse;

final class GetSettlementPageHandler {
  private final GetSettlementPageApplicationServiceV1 service;

  GetSettlementPageHandler(GetSettlementPageApplicationServiceV1 service) {
    this.service = service;
  }

  SettlementPageResponse handle(String userId, APIGatewayV2HTTPEvent request) {
    var query = request.getQueryStringParameters();
    String sellerId = "GET /settlements/me".equals(request.getRouteKey()) ? userId
        : query == null ? null : query.get("sellerId");
    return service.execute(SettlementApiConverter.toPageRequest(sellerId,
        query == null ? null : query.get("month"), query == null ? null : query.get("cursor")));
  }
}
