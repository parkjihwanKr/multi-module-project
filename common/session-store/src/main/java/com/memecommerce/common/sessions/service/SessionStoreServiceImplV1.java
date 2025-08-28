package com.memecommerce.common.sessions.service;

import com.memecommerce.common.sessions.constant.SessionConstants;
import com.memecommerce.common.sessions.converter.SessionConverter;
import com.memecommerce.common.sessions.entity.Session;
import com.memecommerce.common.sessions.repository.SessionRepositoryV1;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

@RequiredArgsConstructor
public class SessionStoreServiceImplV1 implements SessionStoreServiceV1 {

  private final int defaultTtlSec = 86400;
  private final SessionRepositoryV1 sessionRepository;

  // #1 업로드 테스트
  @Override
  public Session create(String userSub, String refreshToken, int ttlSec) {
    String sessionId = UUID.randomUUID().toString();
    Instant now = Instant.now();
    int effectiveTtl = (ttlSec > 0 ? ttlSec : defaultTtlSec);
    Instant exp = now.plusSeconds(effectiveTtl);

    // DynamoDB put
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(SessionConstants.USER_SUB,
        AttributeValue.builder().s(userSub).build());
    item.put(SessionConstants.SESSION_ID,
        AttributeValue.builder().s(sessionId).build());
    item.put(SessionConstants.REFRESH_TOKEN,
        AttributeValue.builder().s(refreshToken).build());
    item.put(SessionConstants.CREATED_AT,
        AttributeValue.builder().n(String.valueOf(now.getEpochSecond())).build());
    item.put(SessionConstants.EXPIRES_AT,
        AttributeValue.builder().n(String.valueOf(exp.getEpochSecond())).build());

    sessionRepository.putItem(item);
    return SessionConverter.toSession(
        sessionId, parseSub(userSub), refreshToken);
  }

  // Secret Manager, SSM Paramter Store의 KMS Rotate 기능 추가
  @Override
  public Session rotate(String sessionId, String newRefreshToken, int ttlSec) {
    Instant now = Instant.now();
    Instant exp = now.plusSeconds(defaultTtlSec);

    sessionRepository.updateItem(sessionId, newRefreshToken, exp);

    return SessionConverter.toSession(sessionId, null, newRefreshToken, now, exp);
  }

  @Override
  public void revoke(String sessionId) {
    sessionRepository.deleteItem(sessionId);
  }

  @Override
  public Optional<Session> findById(String sessionId) {
    var res = sessionRepository.getItem(sessionId);

    if (!res.hasItem() || res.item().isEmpty()) return Optional.empty();

    Map<String, AttributeValue> item = res.item();
    Instant created
        = Instant.ofEpochSecond(Long.parseLong(
            item.get(SessionConstants.CREATED_AT).n()));
    Instant exp
        = Instant.ofEpochSecond(Long.parseLong(
            item.get(SessionConstants.EXPIRES_AT).n()));

    return Optional.of(
        SessionConverter.toSession(
            sessionId, item.get(SessionConstants.USER_SUB).s(),
            item.get(SessionConstants.REFRESH_TOKEN).s(), created, exp));
  }

  private String parseSub(String idToken) {
    if (idToken == null || idToken.isBlank()) {
      return SessionConstants.UNKNOWN_USER_SUB;
    }
    try {
      // JWT 형식: header.payload.signature
      String[] parts = idToken.split("\\.");
      if (parts.length < 2){
        return SessionConstants.UNKNOWN_USER_SUB;
      }

      // payload(base64url) → JSON
      String payloadJson = new String(
          Base64.getUrlDecoder().decode(parts[1]), java.nio.charset.StandardCharsets.UTF_8);

      // 매우 가벼운 추출: "sub":"..." 를 파싱 (원하면 org.json / Jackson 사용)
      int idx = payloadJson.indexOf("\"sub\"");
      if (idx < 0){
        return SessionConstants.UNKNOWN_USER_SUB;
      }

      JsonNode node = new ObjectMapper().readTree(payloadJson);
      String sub = node.path("sub").asText(null);
      return (sub == null || sub.isBlank()) ? SessionConstants.UNKNOWN_USER_SUB : sub;
    } catch (Exception e) {
      return SessionConstants.UNKNOWN_USER_SUB;
    }
  }
}
