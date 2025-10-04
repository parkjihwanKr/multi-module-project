package com.memecommerce.common.warmup.http;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class WarmupHttp {
  private WarmupHttp() {}
  private static final HttpClient CLIENT = HttpClient.newBuilder()
      .version(HttpClient.Version.HTTP_2)
      .followRedirects(HttpClient.Redirect.NEVER)
      //.connectTimeout(Duration.ofMillis(300))
      .build();

  // 항상 같은 HttpClient (재사용)
  public static HttpClient getClient() {
    return CLIENT;
  }

  // 필요할 때 새로운 HttpClient
  public static HttpClient newJdkHttpClient() {
    return HttpClient.newBuilder()
        .connectTimeout(Duration.ofMillis(300))
        .build();
  }

  public static void warmup(HttpClient client) {}

  public static void touch(URI uri){
    if (uri == null) return;
    try {
      HttpRequest req = HttpRequest.newBuilder(uri)
          //.timeout(Duration.ofMillis(400))
          .GET()
          .build();
      CLIENT.sendAsync(req, HttpResponse.BodyHandlers.discarding())
          //.orTimeout(800, TimeUnit.MILLISECONDS)
          .exceptionally(ex -> {
            log.debug("WarmupHttp.touch failed: {}", ex.toString());
            return null;
          });
      log.debug("WarmupHttp.touch triggered for {}", uri);
    } catch (Exception e) {
      log.debug("WarmupHttp.touch error: {}", e.toString());
    }
  }
  public static HttpClient newJdkHttpClient(Duration connectTimeout) {
    return HttpClient.newBuilder()
        .connectTimeout(connectTimeout != null ? connectTimeout : Duration.ofMillis(300))
        .build();
  }

  // 비동기 터치(빠르게 트리거만)
  public static void touchAsync(URI uri) {
    if (uri == null) return;
    try {
      HttpRequest req = HttpRequest.newBuilder(uri)
          //.timeout(Duration.ofMillis(400))
          .GET()
          .build();
      CLIENT.sendAsync(req, HttpResponse.BodyHandlers.discarding())
          //.orTimeout(800, TimeUnit.MILLISECONDS)
          .exceptionally(ex -> { log.debug("WarmupHttp.touchAsync failed: {}", ex.toString()); return null; });
      log.debug("WarmupHttp.touchAsync {}", uri);
    } catch (Exception e) {
      log.debug("WarmupHttp.touchAsync error: {}", e.toString());
    }
  }
}

