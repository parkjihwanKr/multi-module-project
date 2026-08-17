package com.memecommerce.platform.aws.opensearch.client;

import com.memecommerce.platform.aws.opensearch.exception.OpenSearchException;
import com.memecommerce.platform.aws.opensearch.model.request.OpenSearchRequest;
import com.memecommerce.platform.aws.opensearch.model.response.OpenSearchResponse;

import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.http.ContentStreamProvider;
import software.amazon.awssdk.http.HttpExecuteRequest;
import software.amazon.awssdk.http.HttpExecuteResponse;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.SdkHttpFullRequest;
import software.amazon.awssdk.http.SdkHttpMethod;
import software.amazon.awssdk.http.auth.aws.signer.AwsV4HttpSigner;
import software.amazon.awssdk.http.auth.spi.signer.SignedRequest;
import software.amazon.awssdk.identity.spi.AwsCredentialsIdentity;
import software.amazon.awssdk.regions.Region;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class OpenSearchClient implements AutoCloseable {

  private static final String CONTENT_TYPE = "application/json";

  private final String host;
  private final Region region;

  private final SdkHttpClient httpClient;
  private final AwsCredentialsProvider credentialsProvider;
  private final AwsV4HttpSigner signer;
  private final String signingServiceName;

  OpenSearchClient(
      String host,
      Region region,
      SdkHttpClient httpClient,
      AwsCredentialsProvider credentialsProvider,
      String signingServiceName
  ) {
    this.host = normalizeHost(host);
    this.region = region;
    this.httpClient = httpClient;
    this.credentialsProvider = credentialsProvider;
    this.signer = AwsV4HttpSigner.create();
    this.signingServiceName = signingServiceName;
  }

  public OpenSearchResponse execute(
      OpenSearchRequest request
  ) {
    try {

      byte[] payload = toPayload(
          request.body()
      );

      SdkHttpFullRequest unsignedRequest =
          createUnsignedRequest(
              request,
              payload
          );

      AwsCredentialsIdentity credentials =
          credentialsProvider
              .resolveCredentials();

      SignedRequest signedRequest =
          signer.sign(
              builder -> builder
                  .identity(credentials)
                  .request(unsignedRequest)
                  .payload(
                      payload.length == 0
                          ? null
                          : ContentStreamProvider.fromByteArray(
                              payload
                          )
                  )
                  .putProperty(
                      AwsV4HttpSigner.SERVICE_SIGNING_NAME,
                      signingServiceName
                  )
                  .putProperty(
                      AwsV4HttpSigner.REGION_NAME,
                      region.id()
                  )
          );

      HttpExecuteRequest executeRequest =
          HttpExecuteRequest
              .builder()
              .request(
                  signedRequest.request()
              )
              .contentStreamProvider(
                  payload.length == 0
                      ? null
                      : ContentStreamProvider.fromByteArray(
                          payload
                      )
              )
              .build();

      HttpExecuteResponse executeResponse =
          httpClient
              .prepareRequest(
                  executeRequest
              )
              .call();

      OpenSearchResponse response =
          OpenSearchResponse.of(
              executeResponse
                  .httpResponse()
                  .statusCode(),
              readResponseBody(
                  executeResponse
              )
          );

      validateResponse(
          response
      );

      return response;

    } catch (OpenSearchException exception) {
      throw exception;

    } catch (Exception exception) {
      throw OpenSearchException.requestFailure(
          exception
      );
    }
  }

  private SdkHttpFullRequest createUnsignedRequest(
      OpenSearchRequest request,
      byte[] payload
  ) {

    SdkHttpFullRequest.Builder builder =
        SdkHttpFullRequest
            .builder()
            .method(
                SdkHttpMethod.fromValue(
                    request.method()
                )
            )
            .uri(
                URI.create(
                    "https://"
                        + host
                        + normalizePath(
                        request.path()
                    )
                )
            )
            .putHeader(
                "Content-Type",
                CONTENT_TYPE
            );

    for (
        Map.Entry<String, String> entry
        : request.queryParameters().entrySet()
    ) {

      builder.putRawQueryParameter(
          entry.getKey(),
          entry.getValue()
      );
    }

    if (payload.length > 0) {

      builder.contentStreamProvider(
          ContentStreamProvider.fromByteArray(
              payload
          )
      );
    }

    return builder.build();
  }

  private String readResponseBody(
      HttpExecuteResponse response
  ) {

    return response
        .responseBody()
        .map(this::readInputStream)
        .orElse("");
  }

  private String readInputStream(
      InputStream inputStream
  ) {
    try (inputStream) {

      return new String(
          inputStream.readAllBytes(),
          StandardCharsets.UTF_8
      );

    } catch (IOException exception) {

      throw OpenSearchException.responseReadFailure(
          exception
      );
    }
  }

  private void validateResponse(
      OpenSearchResponse response
  ) {

    if (response.isSuccessful()) {
      return;
    }

    throw OpenSearchException.responseFailure(
        response.statusCode(),
        response.body()
    );
  }

  private static byte[] toPayload(
      String body
  ) {

    if (body == null || body.isBlank()) {
      return new byte[0];
    }

    return body.getBytes(
        StandardCharsets.UTF_8
    );
  }

  private static String normalizeHost(
      String host
  ) {

    return host
        .replace("https://", "")
        .replace("http://", "")
        .replaceAll("/+$", "");
  }

  private static String normalizePath(
      String path
  ) {

    if (path.startsWith("/")) {
      return path;
    }

    return "/" + path;
  }

  @Override
  public void close() {
    httpClient.close();
  }
}
