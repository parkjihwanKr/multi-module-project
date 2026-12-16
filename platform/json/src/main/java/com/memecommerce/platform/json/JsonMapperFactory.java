package com.memecommerce.platform.json;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

public final class JsonMapperFactory {
  private JsonMapperFactory() {}

  // 일반적으로 사용하는 JsonMapper
  public static ObjectMapper defaultMapper() {
    return JsonMapper.builder()
        // key = value에서 value가 null 일 때, key/value를 출력하지 않음. NULL 값은 출력하지 않겠다.
        .serializationInclusion(JsonInclude.Include.NON_NULL)
        // disable = true -> Instants 저장
        // disbale = false -> ISO-8601 포멧
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        //  KST 시간 설정 하는 방법
        // .defaultTimeZone(TimeZone.getTimeZone("Asia/Seoul"))
        .build()
        .registerModule(new JavaTimeModule());
  }

  // 외부 연동 인프라와의 Json을 주고 받아야할 경우에 사용
  public static ObjectMapper externalApiMapper(){
    return JsonMapper.builder()
        .serializationInclusion(JsonInclude.Include.NON_NULL)
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        // TossPayment와 같은 외부 결제 연동 시스템에서 주는 필드 중, DTO에서 받지 않으면 조용히 무시
        .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        .build()
        .registerModule(new JavaTimeModule());
  }
}
