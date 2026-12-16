package com.memecommerce.platform.aws.ddb;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.http.ExecutableHttpRequest;
import software.amazon.awssdk.http.HttpExecuteResponse;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.SdkHttpResponse;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

/** 실제 네트워크 없이 SDK의 재시도 경계를 검증한다. */
class SessionAuthorizationDdbClientsTest {
  private HttpExecuteResponse reply(int status, String type) {
    String body = status == 200 ? "{\"Items\":[],\"Count\":0}" :
        "{\"__type\":\"com.amazonaws.dynamodb.v20120810#" + type + "\",\"message\":\"test failure\"}";
    return HttpExecuteResponse.builder().response(SdkHttpResponse.builder().statusCode(status)
        .headers(Map.of("Content-Type", List.of("application/x-amz-json-1.0"))).build())
        .responseBody(AbortableInputStream.create(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)))).build();
  }

  @Test void transientFailuresAreRetriedButCappedAtThreeAttempts() throws Exception {
    var http = mock(SdkHttpClient.class);
    var call = mock(ExecutableHttpRequest.class);
    when(http.prepareRequest(any())).thenReturn(call);
    when(call.call()).thenAnswer(i -> reply(500, "InternalServerError"));
    try (var ddb = SessionAuthorizationDdbClients.clientBuilder().httpClient(http)
        .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("test", "test"))).build()) {
      assertThrows(DynamoDbException.class, () -> ddb.query(QueryRequest.builder().tableName("sessions").build()));
      verify(call, times(3)).call();
    }
  }

  @Test void throttlingCanRecoverAndAccessDeniedIsNotRetried() throws Exception {
    var http = mock(SdkHttpClient.class);
    var call = mock(ExecutableHttpRequest.class);
    when(http.prepareRequest(any())).thenReturn(call);
    when(call.call()).thenAnswer(i -> reply(400, "ProvisionedThroughputExceededException"))
        .thenAnswer(i -> reply(200, ""));
    try (var ddb = SessionAuthorizationDdbClients.clientBuilder().httpClient(http)
        .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("test", "test"))).build()) {
      assertTrue(ddb.query(QueryRequest.builder().tableName("sessions").build()).items().isEmpty());
      verify(call, times(2)).call();
      clearInvocations(call);
      when(call.call()).thenAnswer(i -> reply(400, "AccessDeniedException"));
      assertThrows(DynamoDbException.class, () -> ddb.query(QueryRequest.builder().tableName("sessions").build()));
      verify(call, times(1)).call();
    }
  }
}
