package com.memecommerce.preAuth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;

public class PreAuthenticationHandler implements RequestHandler<Map<String, Object>, Map<String, Object>> {

  // #1 테스트
  @Override
  public Map<String, Object> handleRequest(Map<String, Object> event, Context context) {
    Map<String, Object> request = (Map<String, Object>) event.get("request");
    Map<String, String> userAttributes = (Map<String, String>) request.get("userAttributes");

/*
    // 전체 이벤트 로깅
    context.getLogger().log("Full event: " + event);
    // 유저 속성만 따로 로깅
    context.getLogger().log("UserAttributes: " + userAttributes);
*/

    // 1. 필수 카카오 동의항목 체크 (Cognito 표준/커스텀 속성 기준)
    String[] kakaoRequiredAttrs = {
        "email",
        "name",
        "gender",
        "phone_number",
        "custom:age_range",
        "custom:birthyear",
        "custom:birthday"
    };

/*
    context.getLogger().log(userAttributes.toString());
*/

    for (String attr : kakaoRequiredAttrs) {
      String value = userAttributes.get(attr);

      if (value == null || value.isEmpty()) {
        context.getLogger().log("필수 항목 누락: " + attr);
        throw new RuntimeException("필수 항목 누락: " + attr);
      }
    }

    // 1. account_email event에 추가 및 account_email 제거
    String kakaoEmail = userAttributes.get("email");
    userAttributes.remove(kakaoEmail);
    userAttributes.put("email",kakaoEmail);

    // 2. birthyear + birthday → 표준 birthdate(YYYY-MM-DD)로 합쳐 저장
    // "birthyear" 또는 "custom:birthyear" 둘 다 인식
    String birthyear = userAttributes.get("birthyear");
    if (birthyear == null) {
      birthyear = userAttributes.get("custom:birthyear");
    }
    String birthday = userAttributes.get("birthday");
    if (birthday == null) {
      birthday = userAttributes.get("custom:birthday");
    }
    if (birthyear != null && birthday != null && birthday.length() == 4) {
      String mm = birthday.substring(0, 2);
      String dd = birthday.substring(2, 4);
      String birthdate = birthyear + "-" + mm + "-" + dd;
      userAttributes.put("birthdate", birthdate); // 표준 속성에 저장 (YYYY-MM-DD)
      // 합치고 나서 제거
      userAttributes.remove("birthyear");
      userAttributes.remove("birthday");
      userAttributes.remove("custom:birthyear");
      userAttributes.remove("custom:birthday");
    }

    // 2-1. 나이 계산 후 "age" 필드 추가
    String birthdateStr = userAttributes.get("birthdate");
    if (birthdateStr == null) {
      birthdateStr = userAttributes.get("custom:birthdate");
    }
    if (birthdateStr != null && birthdateStr.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      try {
        LocalDate birthdate = LocalDate.parse(
            birthdateStr, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        LocalDate today = LocalDate.now();
        int age = Period.between(birthdate, today).getYears();
        userAttributes.put("age", String.valueOf(age));  // 값은 String 타입으로 저장

        // 2-2. age_group 추가 (20대 → 20s, 30대 → 30s 등)
        int ageGroupDecade = (age / 10) * 10;  // 예: 32 → 30
        String ageGroupStr = ageGroupDecade + "s";  // "30s"
        userAttributes.remove("age_range");
        userAttributes.remove("custom:age_range");
        userAttributes.put("custom:age_group", ageGroupStr);

      } catch (Exception e) {
        context.getLogger().log("Failed to parse birthdate for age calculation: " + birthdateStr);
      }
    }

    // 검증 통과 로그
    context.getLogger().log("All required Kakao attributes received and birthdate composed: " + userAttributes);

    Map<String, String> newUserAttributes = new HashMap<>();
    Iterator<Entry<String, String>> iter = userAttributes.entrySet().iterator();
    while (iter.hasNext()) {
      Map.Entry<String, String> entry = iter.next();
      String key = entry.getKey();
      String value = entry.getValue();

      // 'custom:' 붙인 새 키 이름
      String newKey;
      if (key.startsWith("custom:")) {
        newKey = key; // 이미 custom: 붙어있으면 그대로 사용
      } else {
        newKey = "custom:" + key;
      }

      newUserAttributes.put(newKey, value);
    }

    // 기존 map을 새 map으로 교체
    request.put("userAttributes", newUserAttributes);

    return event;
  }
}
