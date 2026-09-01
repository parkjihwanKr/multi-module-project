package com.memecommerce.platform.lambda.http.gateway;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * https://docs.aws.amazon.com/ko_kr/apigateway/latest/developerguide/http-api-develop-integrations-lambda.html
 * HTTP API(v2)
 * - 메서드 requestContext.http.method
 * - 헤더: getHeaders()
 * - 바디: getBody()
 * -  requestContext.authorizer.jwt.claims
 */
public class ApiGwV2RequestAdapter implements GatewayHttpRequest {
  private final APIGatewayV2HTTPEvent ev;

  public ApiGwV2RequestAdapter(APIGatewayV2HTTPEvent ev) {
    this.ev = ev;
  }

  @Override
  public String method() {
    var ctx = ev.getRequestContext();
    return (ctx != null && ctx.getHttp() != null) ? ctx.getHttp().getMethod() : null;
  }

  @Override
  public Map<String, String> headers() {
    return ev.getHeaders() != null ? ev.getHeaders() : Collections.emptyMap();
  }

  @Override
  public String body() {
    return ev.getBody();
  }

  @Override
  public Map<String, Object> claims() {
    var ctx = ev.getRequestContext();
    if (ctx == null || ctx.getAuthorizer() == null) {
      return Collections.emptyMap();
    }
    Map<String, Object> lambda = ctx.getAuthorizer().getLambda();
    if (lambda != null && !lambda.isEmpty()) {
      return new HashMap<>(lambda);
    }
    if (ctx.getAuthorizer().getJwt() == null) {
      return Collections.emptyMap();
    }
    Map<String, ?> raw = ctx.getAuthorizer().getJwt().getClaims();
    if (raw == null || raw.isEmpty()) return Collections.emptyMap();

    Map<String, Object> out = new HashMap<>();
    raw.forEach((k, v) -> out.put(String.valueOf(k), v));
    return out;
  }

  public String pathParam(String name) {
    Map<String, String> pathParams = ev.getPathParameters();
    if (pathParams == null || pathParams.isEmpty())
      return null;

    String value = pathParams.get(name);
    if (value == null)
      return null;

    return value.trim();
  }

  public String queryParam(String name) {
    Map<String, String> qsp = ev.getQueryStringParameters();
    if (qsp == null) return null;
    return qsp.get(name);
  }
}
