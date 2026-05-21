package com.memecommerce.emoji.infra.codec;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

@RequiredArgsConstructor
public class EmojiCursorCodec {
  private final ObjectMapper objectMapper;

  public String encode(Map<String, AttributeValue> lastEvaluatedKey) {
    // 1) 마지막 키가 없으면 다음 페이지 없음
    if (lastEvaluatedKey == null || lastEvaluatedKey.isEmpty()) return null;

    try {
      // 2) low-level key를 payload로 축약
      Map<String, Map<String, String>> payload = new HashMap<>();

      for (Map.Entry<String, AttributeValue> entry : lastEvaluatedKey.entrySet()) {
        AttributeValue value = entry.getValue();
        Map<String, String> encoded = new HashMap<>();

        if (value.s() != null)         encoded.put("s", value.s());
        else if (value.n() != null)    encoded.put("n", value.n());
        else if (value.bool() != null) encoded.put("bool", String.valueOf(value.bool()));
        else                           continue;

        payload.put(entry.getKey(), encoded);
      }

      // 3) json -> base64url 인코딩
      String json = objectMapper.writeValueAsString(payload);
      return Base64.getUrlEncoder()
          .withoutPadding()
          .encodeToString(json.getBytes(StandardCharsets.UTF_8));
    } catch (Exception e) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT, "커서 인코딩 실패.");
    }
  }

  public Map<String, AttributeValue> decode(String cursor) {
    // 1) cursor가 없으면 첫 페이지 조회
    if (cursor == null || cursor.isBlank()) {
      return null;
    }

    try {
      // 2) base64url -> json 디코딩
      byte[] decodedBytes = Base64.getUrlDecoder().decode(cursor);
      String json = new String(decodedBytes, StandardCharsets.UTF_8);

      // 3) payload 복원
      Map<String, Map<String, String>> payload
          = objectMapper.readValue(json, new TypeReference<>() {});

      if (payload == null || payload.isEmpty()) return null;

      // 4) payload -> exclusiveStartKey 변환
      Map<String, AttributeValue> exclusiveStartKey = new HashMap<>();

      for (Map.Entry<String, Map<String, String>> entry : payload.entrySet()) {
        Map<String, String> encoded = entry.getValue();

        if (encoded.containsKey("s")) {
          exclusiveStartKey.put(entry.getKey(),
              AttributeValue.builder().s(encoded.get("s")).build());
          continue;
        }

        if (encoded.containsKey("n")) {
          exclusiveStartKey.put(entry.getKey(),
              AttributeValue.builder().n(encoded.get("n")).build());
          continue;
        }

        if (encoded.containsKey("bool")) {
          exclusiveStartKey.put(entry.getKey(),
              AttributeValue.builder().bool(Boolean.parseBoolean(encoded.get("bool"))).build());
        }
      }

      return exclusiveStartKey.isEmpty() ? null : exclusiveStartKey;
    } catch (Exception e) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT, "커서 디코딩 실패.");
    }
  }
}
