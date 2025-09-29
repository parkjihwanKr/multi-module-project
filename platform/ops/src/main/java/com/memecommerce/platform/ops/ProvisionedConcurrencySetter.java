package com.memecommerce.platform.ops;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.lambda.LambdaClient;
import software.amazon.awssdk.services.lambda.model.PutProvisionedConcurrencyConfigRequest;

import java.util.Map;

@Slf4j
public class ProvisionedConcurrencySetter implements RequestHandler<Map<String, Object>, Map<String, Object>> {

  private static final LambdaClient LAMBDA = LambdaClient.create();

  @Override
  public Map<String, Object> handleRequest(Map<String, Object> event, Context context) {
    // 1. 트리거 함수 이름, 어떤 별칭에서 처리하는지 파라미터 검증
    String triggerFn = str(event.getOrDefault(
        "api-auth-callback", System.getenv("TRIGGER_FUNCTION_NAME")));
    // dev
    String qualifier = str(event.getOrDefault("Qualifier", System.getenv("TARGET_ALIAS")));
    if (isBlank(triggerFn) || isBlank(qualifier)) {
      return Map.of("ok", false, "error", "FunctionName and Qualifier are required");
    }

    // 2. Provision Concurrency 특정 시간대의 처리
    // ex) 10:00 pc 1, 18:00 pc 0
    Integer pce = toInt(event.get("ProvisionedConcurrentExecutions"));
    if (pce == null) {
      throw new RuntimeException("Provision Concurrency 변수 미등록으로 인한 설정 불가");
    }

    // 3. trigger lambda fn에 pc 설정
    try {
      var req = PutProvisionedConcurrencyConfigRequest.builder()
          .functionName(triggerFn)
          .qualifier(qualifier)
          .provisionedConcurrentExecutions(pce)
          .build();
      var resp = LAMBDA.putProvisionedConcurrencyConfig(req);
      return Map.of(
          "ok", true,
          "applied", Map.of("FunctionName", triggerFn, "Qualifier", qualifier, "PCE", pce),
          "requestId", resp.responseMetadata().requestId()
      );
    } catch (Exception e) {
      log.error("error : {}",e.getMessage());
      return Map.of(
          "ok", false,
          "error", e.toString(),
          "applied", Map.of(
              "FunctionName", triggerFn, "Qualifier", qualifier, "PCE", pce)
      );
    }
  }

  private static String str(Object o) {
    return o == null ? null : String.valueOf(o);
  }
  private static Integer toInt(Object o) {
    try { return (o == null) ? null : Integer.parseInt(String.valueOf(o)); }
    catch (Exception ignore) { return null; }
  }
  private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
}
