package com.memecommerce.promotion.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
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
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;

// Lambda Func name : reject-promotion-adapters
// Route Path : PATCH /v1/promotions/{id}/reject
public class RejectPromotionHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final PromotionApplicationServiceV1 applicationService;
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  public RejectPromotionHandler(){
    this(PlatformWiring.promotionApplicationService());
  }

  public RejectPromotionHandler(PromotionApplicationServiceV1 applicationService) {
    this.applicationService = applicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);
    try {
      String sub = AuthClaims.extractSub(httpRequest);

      // 3) id ?占쎌씤
      String id = GatewayRequestParams.requirePathParam(httpRequest,"id");

      // 4) ?占쎌떛 + Bean Validation (?占쎌떇/踰붿쐞)
      if (httpRequest.body() == null || httpRequest.body().isBlank()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", "?占쎌젙???占쎈줈紐⑥뀡 ?占쎌껌 蹂몃Ц???占쎌슂?占쎈땲??", t0);
      }

      PromotionRequestDto.RejectDto dto
          = OM.readValue(httpRequest.body(), PromotionRequestDto.RejectDto.class);
      if (dto == null) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", "?占쎌젙???占쎈줈紐⑥뀡 ?占쎌껌 蹂몃Ц???占쎌슂?占쎈땲??", t0);
      }

      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), joinMessages(violations), t0);
      }

      // 5) ?占쎈줈紐⑥뀡 嫄곗젅 ?占쎌껌
      PatchPromotionResponse response = applicationService.reject(
          PromotionApiConverter.toRejectRequest(sub, id, dto));

      // 6) 理쒖쥌 ?占쎈떟
      StandardResponse<PatchPromotionResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest(ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER-ERROR", "?占쎈윭", t0);
    }
  }

  private static String joinMessages(Set<ConstraintViolation<PromotionRequestDto.RejectDto>> v) {
    return v.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }
}

