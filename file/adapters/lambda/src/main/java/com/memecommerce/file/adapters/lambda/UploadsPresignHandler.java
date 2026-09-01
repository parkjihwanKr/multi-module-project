package com.memecommerce.file.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.file.api.converter.FileApiConverter;
import com.memecommerce.file.api.dto.FileRequestDto;
import com.memecommerce.file.contract.app.FileApplicationServiceV1;
import com.memecommerce.file.contract.response.PresignResponse;
import com.memecommerce.file.wiring.FileWiring;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

// 테스트 3
// Route Path : "POST /v1/uploads/presign"
// Lambda Func name : uploads-presign-handler
@Slf4j
public class UploadsPresignHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final FileApplicationServiceV1 fileApplicationService;
  private final ObjectMapper objectMapper;

  public UploadsPresignHandler() {
    this(
        FileWiring.fileApplicationService(),
        JsonMapperFactory.defaultMapper());
  }

  public UploadsPresignHandler(FileApplicationServiceV1 fileApplicationService) {
    this(fileApplicationService, JsonMapperFactory.defaultMapper());
  }

  UploadsPresignHandler(
      FileApplicationServiceV1 fileApplicationService,
      ObjectMapper objectMapper
  ) {
    this.fileApplicationService = fileApplicationService;
    this.objectMapper = objectMapper;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context ctx) {
    long t0 = System.nanoTime();

    try {
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

      String sub = AuthClaims.extractSub(req);
      String pubId = AuthClaims.extractPubId(req);
      String nickname = AuthClaims.extractNickname(req);
      if (sub == null || sub.isBlank()
          || pubId == null || pubId.isBlank()
          || nickname == null || nickname.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            t0);
      }

      FileRequestDto.PresignDto dto =
          objectMapper.readValue(req.body(), FileRequestDto.PresignDto.class);

      List<String> validationMessages = validatePresignDto(dto);
      if (!validationMessages.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALID-ERROR",
            String.join(", ", validationMessages),
            t0);
      }

      PresignResponse presignResponse =
          fileApplicationService.presign(
              FileApiConverter.toPresignUploadsRequest(dto, sub, pubId, nickname));

      StandardResponse<PresignResponse> payload = StandardResponse.ok(presignResponse);
      return ApiSuccessResponses.ok(payload, t0, ctx.getAwsRequestId());

    } catch (BusinessException e) {
      String errorCode = e.getErrorCode();

      log.warn("presign business error. code={}, message={}", errorCode, e.getMessage());

      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode),
          errorCode,
          e.getMessage(),
          t0);

    } catch (Exception e) {
      log.error("presign fatal error", e);

      return ApiErrorResponses.serverError(
          "SERVER-ERROR",
          "파일 업로드 URL 생성 중 오류가 발생했습니다.",
          t0);
    }
  }

  private static List<String> validatePresignDto(FileRequestDto.PresignDto dto) {
    List<String> messages = new ArrayList<>();

    if (dto == null) {
      messages.add("요청 본문은 필수입니다.");
      return messages;
    }

    List<FileRequestDto.PresignFileDto> files = dto.getFiles();

    if (files == null) {
      messages.add("files는 필수입니다.");
      return messages;
    }

    if (files.isEmpty() || files.size() > 10) {
      messages.add("files는 1~10개여야 합니다.");
      return messages;
    }

    for (int i = 0; i < files.size(); i++) {
      FileRequestDto.PresignFileDto file = files.get(i);
      int index = i + 1;

      if (file == null) {
        messages.add("files[" + index + "]는 필수입니다.");
        continue;
      }

      if (isBlank(file.getClientFileId())) {
        messages.add("files[" + index + "].clientFileId는 필수입니다.");
      }

      if (isBlank(file.getFilename())) {
        messages.add("files[" + index + "].filename은 필수입니다.");
      }

      if (isBlank(file.getMimeType())) {
        messages.add("files[" + index + "].mimeType은 필수입니다.");
      }

      if (file.getSize() == null) {
        messages.add("files[" + index + "].size는 필수입니다.");
      } else if (file.getSize() < 1) {
        messages.add("files[" + index + "].size는 1 이상이어야 합니다.");
      }

      if (isBlank(file.getType())) {
        messages.add("files[" + index + "].type은 필수입니다.");
      }

      if (isProductUploadType(file.getType()) && isBlank(file.getProductName())) {
        messages.add("files[" + index + "].productName is required for product uploads");
      }
    }

    return messages;
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private static boolean isProductUploadType(String type) {
    return "product-image".equalsIgnoreCase(type)
        || "product-cert".equalsIgnoreCase(type);
  }

}
