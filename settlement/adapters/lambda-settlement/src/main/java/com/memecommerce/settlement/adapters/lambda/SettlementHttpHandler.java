package com.memecommerce.settlement.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.settlement.wiring.SettlementWiring;
import java.time.DateTimeException;
import java.util.Locale;
import java.util.Set;

public final class SettlementHttpHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final Set<String> ELIGIBLE = Set.of("SELLER", "ADMIN", "ILLUSTRATOR", "ILLUSTRACTOR");
  private final GetSettlementPolicyHandler getPolicy;
  private final AcceptSettlementPolicyHandler acceptPolicy;
  private final GetSettlementPageHandler getPage;
  private final RecordSettlementPayoutHandler recordPayout;

  public SettlementHttpHandler() {
    this(SettlementWiring.applicationServices());
  }

  SettlementHttpHandler(SettlementWiring.ApplicationServices services) {
    getPolicy = new GetSettlementPolicyHandler(services.getPolicy());
    acceptPolicy = new AcceptSettlementPolicyHandler(services.acceptPolicy());
    getPage = new GetSettlementPageHandler(services.getPage());
    recordPayout = new RecordSettlementPayoutHandler(services.recordPayout());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long started = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);
    String userId = AuthClaims.extractSub(request);
    String rawRole = AuthClaims.extractRole(request);
    String role = rawRole == null ? "" : rawRole.toUpperCase(Locale.ROOT).replaceFirst("^ROLE_", "");
    String route = event.getRouteKey();
    boolean policyRoute = route != null && route.contains("/settlements/policy");
    if (userId == null || route == null || (!policyRoute && !ELIGIBLE.contains(role))
        || (route.contains("/admin") && !"ADMIN".equals(role)))
      return ApiErrorResponses.forbidden("FORBIDDEN", "정산 접근 권한이 필요합니다.", started);

    try {
      Object result = switch (route) {
        case "GET /settlements/policy" -> getPolicy.handle(userId, event);
        case "POST /settlements/policy/accept" -> acceptPolicy.handle(userId, event);
        case "GET /settlements/me", "GET /settlements/admin" -> getPage.handle(userId, event);
        case "POST /settlements/admin/payout" -> recordPayout.handle(userId, event);
        default -> throw new IllegalArgumentException("지원하지 않는 정산 요청입니다.");
      };
      return ApiSuccessResponses.ok(StandardResponse.ok(result), started,
          context == null ? null : context.getAwsRequestId());
    } catch (BusinessException error) {
      return ApiErrorResponses.from(error, started);
    } catch (IllegalArgumentException | DateTimeException | JsonProcessingException error) {
      return ApiErrorResponses.badRequest("INVALID-SETTLEMENT-REQUEST", error.getMessage(), started);
    } catch (Exception error) {
      return ApiErrorResponses.unexpected(error, started);
    }
  }
}
