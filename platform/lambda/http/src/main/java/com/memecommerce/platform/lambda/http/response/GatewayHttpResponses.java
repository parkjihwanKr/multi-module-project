import com.memecommerce.platform.json.Jsons;
import com.memecommerce.platform.lambda.http.response.GatewayHttpResponse;
import java.util.HashMap;
import java.util.Map;

public final class GatewayHttpResponses {
  private GatewayHttpResponses() {}

  public static GatewayHttpResponse json(
      int status,
      Map<String, String> headers,
      Object body
  ) {
    return GatewayHttpResponse.of(
        status,
        withJsonContentType(headers),
        Jsons.stringifyOrNull(body)
    );
  }

  public static GatewayHttpResponse jsonString(
      int status,
      Map<String, String> headers,
      String json
  ) {
    return GatewayHttpResponse.of(
        status,
        withJsonContentType(headers),
        json == null ? "" : json
    );
  }

  private static Map<String, String> withJsonContentType(Map<String, String> headers) {
    Map<String, String> next = new HashMap<>(headers == null ? Map.of() : headers);
    next.put("Content-Type", "application/json; charset=utf-8");
    return Map.copyOf(next);
  }
}