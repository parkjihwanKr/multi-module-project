package com.memecommerce.common.api;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;

@FunctionalInterface
public interface Handler {
  APIGatewayProxyResponseEvent handle(ReqCtx ctx);
}