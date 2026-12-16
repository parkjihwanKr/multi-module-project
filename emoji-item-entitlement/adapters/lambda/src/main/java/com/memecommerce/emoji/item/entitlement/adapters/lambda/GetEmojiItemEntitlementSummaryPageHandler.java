package com.memecommerce.emoji.item.entitlement.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.item.entitlement.api.converter.EmojiItemEntitlementConverter;
import com.memecommerce.emoji.item.entitlement.contract.app.EmojiItemEntitlementApplicationServiceV1;
import com.memecommerce.emoji.item.entitlement.contract.usecase.request.GetEmojiItemEntitlementSummaryPageRequest;
import com.memecommerce.emoji.item.entitlement.contract.usecase.response.GetEmojiItemEntitlementSummaryPageResponse;
import com.memecommerce.emoji.item.entitlement.wiring.EmojiItemEntitlementWiring;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : get-my-emoji-item-entitlement-adapters
// Route Path : GET /v1/my-emoji-items?type="EMOJI_ITEM"&cursor=eyJwayI6...&size=10
@Slf4j
public class GetEmojiItemEntitlementSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final String TYPE_QUERY_PARAM = "type";
  private static final String IS_DERIVATIVE_QUERY_PARAM = "isDerivative";
  private static final int DEFAULT_PAGE_SIZE = 10;

  private final EmojiItemEntitlementApplicationServiceV1 applicationService;

  public GetEmojiItemEntitlementSummaryPageHandler() {
    this(EmojiItemEntitlementWiring.applicationService());
  }

  public GetEmojiItemEntitlementSummaryPageHandler(
      EmojiItemEntitlementApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      GatewayHttpRequest request = new ApiGwV2RequestAdapter(event);
      ApiGwV2RequestAdapter httpRequest = new ApiGwV2RequestAdapter(event);
      log.info(
          "[GetEmojiItemEntitlementSummaryPage] request adapted. elapsedMs={}",
          elapsedMillis(startedAtNanos));

      if ("OPTIONS".equalsIgnoreCase(httpRequest.method())) {
        return ApiSuccessResponses.noContents(
            startedAtNanos, (context == null ? null : context.getAwsRequestId()));
      }

      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      String cursor =
          GatewayRequestParams.queryParamOrEmpty(httpRequest, PageQueryParamNames.CURSOR);
      int size =
          PageRequest.parseIntOrClamp(
              GatewayRequestParams.queryParamOrEmpty(httpRequest, PageQueryParamNames.SIZE),
              DEFAULT_PAGE_SIZE,
              PageRequestDefaults.MIN_SIZE,
              PageRequestDefaults.MAX_SIZE);
      String typeRaw = GatewayRequestParams.queryParamOrEmpty(httpRequest, TYPE_QUERY_PARAM);
      Boolean isDerivative =
          optionalBoolean(
              GatewayRequestParams.queryParamOrEmpty(httpRequest, IS_DERIVATIVE_QUERY_PARAM),
              IS_DERIVATIVE_QUERY_PARAM);

      PageRequest pageRequest = PageRequest.of(size, cursor);
      GetEmojiItemEntitlementSummaryPageRequest appRequest =
          EmojiItemEntitlementConverter.toGetSummaryPageRequest(
              pageRequest, sub, typeRaw, isDerivative);

      PageResult<GetEmojiItemEntitlementSummaryPageResponse> responsePage =
          applicationService.getMySummaryPage(appRequest);

      StandardResponse<PageResult<GetEmojiItemEntitlementSummaryPageResponse>> payload =
          StandardResponse.ok(responsePage);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000;
  }

  private static Boolean optionalBoolean(String value, String fieldName) {
    String normalized = PageRequest.trimToNull(value);
    if (normalized == null) {
      return null;
    }
    if ("true".equalsIgnoreCase(normalized)) {
      return true;
    }
    if ("false".equalsIgnoreCase(normalized)) {
      return false;
    }
    throw new IllegalArgumentException(fieldName + "은 true 또는 false여야 합니다.");
  }
}
