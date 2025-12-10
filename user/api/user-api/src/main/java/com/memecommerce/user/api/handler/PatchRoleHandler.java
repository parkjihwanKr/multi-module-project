package com.memecommerce.user.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.domain.DomainType;
import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.file.domain.service.FileServiceV1;
import com.memecommerce.file.infra.factory.FileServiceFactory;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.user.api.dto.UserRequestDto;
import com.memecommerce.user.api.dto.UserRequestDto.PatchRoleDto;
import com.memecommerce.user.api.dto.UserRequestDto.PatchRoleDto.FileMeta;
import com.memecommerce.user.api.dto.UserView;
import com.memecommerce.user.api.utils.ExtractUtils;
import com.memecommerce.user.api.utils.FileUtils;
import com.memecommerce.user.api.utils.FileUtils.UploadedFile;
import com.memecommerce.user.domain.dto.PatchRoleResult;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.port.service.UserServiceV1;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

// error fix
@Slf4j
public class PatchRoleHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final UserServiceV1 userService
      = UserPorts.userService();
  private static final FileServiceV1 fileService
      = FileServiceFactory.fromEnv();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  // JavaTimeModule 확인
  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build().registerModule(new JavaTimeModule());

  static {
    try {
      WarmupCore.base();
      String usersTable
          = System.getenv().getOrDefault(
          "USERS_TABLE", "memecommerce-users");
      String fileTable
          = System.getenv().getOrDefault(
          "FILES_TABLE", "memecommerce-files");
      if (usersTable != null && !usersTable.isBlank()) {
        WarmupDdb.warmup(AwsClients.DDB, usersTable, "sub");
      }
      if (fileTable != null && !fileTable.isBlank()) {
        WarmupDdb.warmup(AwsClients.DDB, fileTable, "userSub", "fileId");
      }

      log.info("PatchRoleHandler primed: usersTable={}", usersTable);
      log.info("PatchRoleHandler primed: fileTable={}", fileTable);
    } catch (Throwable t) {
      log.warn("PatchRoleHandler priming failed: {}", t.toString());
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    try {
      // 1) 인증된 사용자인지?
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

      // 2) 서버 DTO 역직렬화
      UserRequestDto.PatchRoleDto requestRoleDto
          = OM.readValue(req.body(), PatchRoleDto.class);
      var violations = VALIDATOR.validate(requestRoleDto);
      if (!violations.isEmpty())
        throw new GlobalCustomException(
            GlobalExceptionCode.VALIDATION_ERROR,
            DomainType.USER.getCode()+"-VALID-ERROR",
            joinMessages(violations));

      // 3) 파일 메타 존재 여부
      List<FileMeta> fileMetas
          = Optional.ofNullable(requestRoleDto.getFileMetas())
          .orElseGet(List::of);

      // 4) 파일 검증 — HEAD 없이 정책 검증만 수행
      String sub = ExtractUtils.extractSub(req);
      List<UploadedFile> files = FileUtils.validateFilesNoHead(fileMetas);

      // 5) 유저 역할 변경 시도
      PatchRoleResult dto
          = userService.patchRoleAndReturn(sub, requestRoleDto.getRole());
      if (dto.getOldRole().equals(dto.getNewRole()))
        throw new UserCustomException(UserExceptionCode.REQUEST_SAME_ROLE);

      // 6) 역할 변경 성공이 확정된 뒤 파일 메타 교체
      List<String> fileKeys
          = fileMetas.stream().map(FileMeta::getKey).toList();
      fileService.replaceRoleProof(sub, fileKeys, dto.getNickname());

      // 7) 응답 구성
      UserView view = UserView.toRoleView(
          dto.getNickname(), dto.getOldRole(), dto.getNewRole(), dto.getStatus(),
          requestRoleDto.getMessage(), files);

      StandardResponse<UserView> payload = StandardResponse.ok(view); 

      // TODO 알림 생성을 Queue를 통해 비동기적으로 관리자에게 보내줄 것
      return ApiSuccessResponses.ok(payload, t0, event.getRequestContext().getRequestId());
    } catch (UserCustomException ce) {
      String errorCode = ce.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode),
          errorCode, ce.getMessage(), t0);
    } catch (JsonProcessingException jpe) {
      return ApiErrorResponses.badRequest("INVALID_JSON", "요청 본문 JSON 파싱 오류", t0);
    } catch (ConditionalCheckFailedException ccfe) {
      return ApiErrorResponses.conflict("USER-CONDITION-FAILED","유저를 찾을 수 없거나 버전 미매칭 오류", t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }

  private static String joinMessages(
      Set<ConstraintViolation<PatchRoleDto>> v) {
    return v.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }
}
