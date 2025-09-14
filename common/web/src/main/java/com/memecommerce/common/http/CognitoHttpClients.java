package com.memecommerce.common.http;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;

public final class CognitoHttpClients {
  private CognitoHttpClients() {}

  // Cognito를 재사용하기 위한 Client 추가
  public static final HttpClient COGNITO = HttpClient.newBuilder()
      .version(HttpClient.Version.HTTP_2)
      .connectTimeout(Duration.ofMillis(300))
      .build();

  // 로그인, 로그 아웃에 자주 사용할 것으로 예상 되는 도메인도 초기화 하는 것이 좋음.
  public static URI tokenUri(String domain) {
    return URI.create(domain + "/oauth2/token");
  }
  public static URI revokeUri(String domain) {
    return URI.create(domain + "/oauth2/revoke");
  }
}
