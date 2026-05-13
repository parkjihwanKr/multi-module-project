package com.memecommerce.platform.lambda.http.gateway;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * ?�당 ?�이로드
 * https://docs.aws.amazon.com/ko_kr/apigateway/latest/developerguide/http-api-develop-integrations-lambda.html
 * HTTP API(v2) ?�벤????공통 HttpRequest ?�댑??
 * - 메서?? requestContext.http.method
 * - ?�더: getHeaders()
 * - 바디: getBody()
 * - ?�레?? requestContext.authorizer.jwt.claims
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
    if (ctx == null || ctx.getAuthorizer() == null || ctx.getAuthorizer().getJwt() == null) {
      return Collections.emptyMap();
    }
    Map<String, ?> raw = ctx.getAuthorizer().getJwt().getClaims();
    if (raw == null || raw.isEmpty()) return Collections.emptyMap();

    // String ?�로 ?�전 변??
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
