package com.memecommerce.promotion.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.api.dto.PromotionRequestDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.PatchDto;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : patch-promotion-adapters
// Route Path : PATCH /v1/promotions/{id}
@Slf4j
public class PatchPromotionHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final PromotionApplicationServiceV1 promotionApplicationService;
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  public PatchPromotionHandler(
      PromotionApplicationServiceV1 promotionApplicationService){
    this.promotionApplicationService = promotionApplicationService;
  }
  public PatchPromotionHandler(){
    this(PlatformWiring.promotionApplicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    // 1) ?占쎄컙 議고쉶
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 2) ?占쎌슜???占쎈낫 異붿텧
      String sub = AuthClaims.extractSub(httpRequest);

      // 3) id ?占쎌씤
      String id = GatewayRequestParams.requirePathParam(httpRequest,"id");

      // 3) ?占쎌떛 + Bean Validation (?占쎌떇/踰붿쐞)
      if (httpRequest.body() == null || httpRequest.body().isBlank()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", "?占쎌젙???占쎈줈紐⑥뀡 ?占쎌껌 蹂몃Ц???占쎌슂?占쎈땲??", t0);
      }

      PromotionRequestDto.PatchDto dto
          = OM.readValue(httpRequest.body(), PromotionRequestDto.PatchDto.class);
      if (dto == null) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", "?占쎌젙???占쎈줈紐⑥뀡 ?占쎌껌 蹂몃Ц???占쎌슂?占쎈땲??", t0);
      }

      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", joinMessages(violations), t0);
      }

      // 4) ?占쏀뭹 ?占쎈뵜 ?占쎈줉 ?占쎌젙
      PatchPromotionResponse response
          = promotionApplicationService.patch(
          PromotionApiConverter.toPatchRequest(sub, id, dto));

      // 5) 理쒖쥌 ?占쎈떟
      StandardResponse<PatchPromotionResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (JsonProcessingException e) {
      return ApiErrorResponses.badRequest(
          ErrorCode.INVALID_JSON.getCode(), "?占쎌껌 蹂몃Ц??JSON ?占쎌떇???占쎈컮瑜댐옙? ?占쎌뒿?占쎈떎.", t0);
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      log.error("Patch promotion handler failed", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", "?占쎈윭", t0);
    }
  }

  private static String joinMessages(Set<ConstraintViolation<PatchDto>> v) {
    return v.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }

  private static int resolveStatus(int status, String errorCode) {
    if (status >= 400 && status < 600) {
      return status;
    }

    int mappedStatus = DomainErrorHttpMapper.toStatusCode(errorCode);
    return mappedStatus >= 400 && mappedStatus < 600 ? mappedStatus : 500;
  }

  private static String normalizeErrorCode(String errorCode) {
    return errorCode == null || errorCode.isBlank()
        ? ErrorCode.SERVER_ERROR.getCode()
        : errorCode;
  }

  private static String normalizeMessage(String message) {
    return message == null || message.isBlank()
        ? "?占쎈줈紐⑥뀡 ?占쎌껌??泥섎━?????占쎌뒿?占쎈떎."
        : message;
  }
}

