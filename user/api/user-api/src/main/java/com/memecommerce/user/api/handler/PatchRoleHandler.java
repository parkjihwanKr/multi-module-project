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
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.file.domain.service.FileServiceV1;
import com.memecommerce.file.infra.factory.FileServiceFactory;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.user.api.dto.UserRequestDto;
import com.memecommerce.user.api.dto.UserRequestDto.PatchRoleDto;
import com.memecommerce.user.api.utils.ExtractUtils;
import com.memecommerce.user.api.utils.FileUtils;
import com.memecommerce.user.api.utils.FileUtils.UploadedFile;
import com.memecommerce.user.domain.dto.PatchRoleResult;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

@Slf4j
public class PatchRoleHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final UserServiceV1 userService
      = UserServiceFactory.fromEnv();
  private static final FileServiceV1 fileService
      = FileServiceFactory.fromEnv();
  // JavaTimeModule 확인
  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build().registerModule(new JavaTimeModule());

  // 역할 요청 파일 보관 버킷 (없으면 기본값)
  private static final String ROLE_FILES_BUCKET =
      System.getenv().getOrDefault("ROLE_FILES_BUCKET", "meme-commerce-bucket");

  static {
    try {
      WarmupCore.base();

      // AwsClients 클래스 로딩(네트워크 I/O 없음)
      var _ddb = AwsClients.DDB;
      var _enh = AwsClients.ENH;
      var _s3  = AwsClients.S3;
      var _ps  = AwsClients.s3Presigner();

      // 환경변수로 DDB 워밍 온/오프 (복원 후엔 재연결 필요하므로 기본 off 권장)
      boolean warmDdb = Boolean.parseBoolean(
          System.getenv().getOrDefault("WARMUP_DDB", "false"));
      if (warmDdb) {
        String usersTable = System.getenv().getOrDefault("USERS_TABLE", "memecommerce-users");
        String fileTable  = System.getenv().getOrDefault("FILES_TABLE", "memecommerce-files");
        if (!usersTable.isBlank()) WarmupDdb.warmup(AwsClients.DDB, usersTable, "sub");
        if (!fileTable.isBlank())  WarmupDdb.warmup(AwsClients.DDB, fileTable, "userSub", "fileId");
        log.info("PatchRoleHandler DDB warmup done: usersTable={}, fileTable={}", usersTable, fileTable);
      }

      // Jackson 예열: 실제 사용하는 DTO로 Serializer/Deserializer 생성
      OM.readerFor(UserRequestDto.PatchRoleDto.class);
      OM.writerFor(PatchRoleResult.class);

      // 샘플 직/역직렬화(리플렉션 경로까지 태워서 SnapStart 스냅샷에 포함)
      String _sampleReq = "{\"role\":\"ADMIN\",\"message\":\"x\",\"fileKeys\":[\"a.png\",\"b.png\"]}";
      OM.readValue(_sampleReq, UserRequestDto.PatchRoleDto.class);
      OM.writeValueAsString(new PatchRoleResult("ROLE_USER","ROLE_ADMIN","ADMIN_PENDING","닉"));

      // 기본 경로 가열
      OM.writeValueAsString(Map.of("ok", true));

      log.info("PatchRoleHandler primed (warmDdb={})", warmDdb);
    } catch (Throwable t) {
      log.warn("PatchRoleHandler priming failed: {}", t.toString());
    }
  }

  /** TODO
   // S3 버킷 이름 : meme-commerce-bucket
   // 저장 프리픽스 users/{your_nickname}/certificates/*으로 저장
   // UUID로 저장할 것
   // 해당 부분을 위한 File Entity 추가할 것
   */
  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    try {
      // 1. 인증된 사용자인지?
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

      // 2. 서버 DTO 역직렬화
      long rqi_t0 = System.nanoTime();
      PatchRoleDto requestRoleInfo = null;
      try{
        requestRoleInfo = OM.readValue(req.body(), PatchRoleDto.class);
        log.info("requestRoleInfo : {}",
            GatewayHttpResponse.toJson(requestRoleInfo));
      }catch (JsonProcessingException jpe){
        long ms = (System.nanoTime() - t0) / 1_000_000;
        var loc = jpe.getLocation();
        log.warn("json-parse error: msg={}, line={}, col={}",
            jpe.getOriginalMessage(),
            loc == null ? -1 : loc.getLineNr(),
            loc == null ? -1 : loc.getColumnNr(),
            jpe);
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                    400, "BAD_REQUEST", jpe.getMessage())
                .withHeader("Server-Timing", "total;dur=" + ms)
                .withHeader("Timing-Allow-Origin", "*"));
      }
      long rqi_t1 = System.nanoTime();
      log.info("timings: objectMapper init time={}ms", (rqi_t1 - rqi_t0) / 1_000_000);

      // 3. DTO 검증
      // 3-1. 바꾸려는 역할, 이유 존재하는지
      if (!requestRoleInfo.isNotNull(requestRoleInfo.getRole())
          || !requestRoleInfo.isNotNull(requestRoleInfo.getMessage())) {
        long ms = (System.nanoTime() - t0) / 1_000_000;
        log.warn("role/message required");
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                    400, "BAD_REQUEST", "role/message required")
                .withHeader("Server-Timing", "total;dur=" + ms)
                .withHeader("Timing-Allow-Origin", "*"));
      }

      // 3-2. 역할을 바꾸기 위한 파일들이 존재하는지
      List<String> fileKeys = Optional.ofNullable(
          requestRoleInfo.getFileKeys()).orElseGet(List::of);
      log.info("fileKeys : {}",
          GatewayHttpResponse.toJson(fileKeys));
      if (!FileUtils.isNotEmptyAndSizeGreaterThanInput(fileKeys, 3)) {
        long ms = (System.nanoTime() - t0) / 1_000_000;
        log.warn("1~3 files required");
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                    400, "BAD_REQUEST", "1~3 files required")
                .withHeader("Server-Timing", "total;dur=" + ms)
                .withHeader("Timing-Allow-Origin", "*"));
      }

      // 4. 파일 키 유효성/태깅만 먼저 확인 (실제 교체는 역할 변경 확인 후)
      long ex_s_t0 = System.nanoTime();
      String sub = ExtractUtils.extractSub(req);
      long ex_s_t1 = System.nanoTime();
      log.info("timings: extract sub time={}ms", (ex_s_t1 - ex_s_t0) / 1_000_000);

      List<UploadedFile> files;
      try {
        files = FileUtils.validateAndTagFiles(
            fileKeys, ROLE_FILES_BUCKET, sub);
      } catch (IllegalArgumentException iae) {
        long ms = (System.nanoTime() - t0) / 1_000_000;
        log.warn("iae : {}", iae.toString());
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                    400, "BAD_REQUEST", iae.getMessage())
                .withHeader("Server-Timing", "total;dur=" + ms)
                .withHeader("Timing-Allow-Origin", "*"));
      }
      log.info("uploaded my files : {}", GatewayHttpResponse.toJson(files));

      // 5. 유저 역할 변경 시도
      // 테스트
      log.info("patchRoleResult start.. ");
      long p_r_t0 = System.nanoTime();
      PatchRoleResult patchRoleResult
          = userService.patchRoleAndReturn(sub, requestRoleInfo.getRole());
      log.info("patchRoleResult end : {}",
          GatewayHttpResponse.toJson(patchRoleResult));
      if (patchRoleResult.getOldRole().equals(patchRoleResult.getNewRole())){
        long ms = (System.nanoTime() - t0) / 1_000_000;
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                    400, "BAD_REQUEST", "동일한 권한 요청, 다른 권한으로 다시 시도해주시길 바랍니다.")
                .withHeader("Server-Timing", "total;dur=" + ms)
                .withHeader("Timing-Allow-Origin", "*"));
      }
      long p_r_t1 = System.nanoTime();
      log.info("timings: patchRole time={}ms", (p_r_t1 - p_r_t0) / 1_000_000);

      // 6. 역할 변경 성공이 확정된 뒤 파일 메타 교체
      log.info("fileService.replaceRoleProof start.. ");
      long u_s3_t0 = System.nanoTime();
      try {
        fileService.replaceRoleProof(
            sub, fileKeys, patchRoleResult.getNickname());
      } catch (IllegalArgumentException iae) {
        long ms = (System.nanoTime() - t0) / 1_000_000;
        log.warn("replaceRoleProof iae : {}", iae.toString());
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                    400, "BAD_REQUEST", iae.getMessage())
                .withHeader("Server-Timing", "total;dur=" + ms)
                .withHeader("Timing-Allow-Origin", "*"));
      }

      log.info("fileService.replaceRoleProof end.. ");
      long u_s3_t1 = System.nanoTime();
      log.info("timings: upload S3 and file init time={}ms", (u_s3_t1 - u_s3_t0) / 1_000_000);

      String requestId = UUID.randomUUID().toString();

      // 7. 응답 구성
      String requestRole = requestRoleInfo.getRole();
      ObjectNode userNode = OM.createObjectNode();
      userNode.put("nickname", patchRoleResult.getNickname());
      if (patchRoleResult.getOldRole() != null && requestRole != null) {
        userNode.put("oldRole", patchRoleResult.getOldRole());
      }
      userNode.put("newRole", patchRoleResult.getNewRole());
      userNode.put("status", patchRoleResult.getStatus());
      userNode.put("message", requestRoleInfo.getMessage());

      ArrayNode filesNode = OM.createArrayNode();
      for (UploadedFile f : files) {
        filesNode.add(OM.createObjectNode()
            .put("key", f.key())
            .put("contentType", f.contentType())
            .put("size", f.size()));
      }

      ObjectNode resp = OM.createObjectNode();
      resp.put("sub", sub);
      resp.put("ok", true);
      resp.put("requestId", requestId);
      resp.set("user", userNode);
      resp.set("files", filesNode);
      resp.put("notice", getDefaultSuccessMessage());

      String json = OM.writeValueAsString(resp);
      GatewayHttpResponse ok = GatewayHttpResponse.jsonOk(json);

      long ms = (System.nanoTime() - t0) / 1_000_000;
      ok.headers().put("Server-Timing", "total;dur=" + ms);
      ok.headers().put("Timing-Allow-Origin", "*");

      // TODO 알림 생성을 Queue를 통해 비동기적으로 관리자에게 보내줄 것
      return GatewayResponsesV2.toGateway(ok);
    } catch (IllegalArgumentException | IllegalStateException ie) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("iae : {}", ie.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(
                  400, "BAD_REQUEST", ie.getMessage())
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));
    } catch (ConditionalCheckFailedException ccfe) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("ddb condition failed: {}", ccfe.getMessage());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(
                  409, "CONDITION-FAILED", "User not found or version mismatch")
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));
    } catch (Exception e) {
      log.warn("PatchRoleHandler error", e);
      long ms = (System.nanoTime() - t0) / 1_000_000;
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(
                  500, "SERVER-ERROR", e.getMessage())
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));
    }
  }

  private String getDefaultSuccessMessage(){
    return "권한 심사 이후, 알림을 발송해드릴 예정입니다.";
  }
}
