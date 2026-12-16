package com.memecommerce.order.infra.ddb.architecture;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** 정책 소유권과 DDB 요청/IO 경계가 다시 합쳐지는 것을 방지한다. */
class OrderDdbRequestArchitectureTest {
  private static final Pattern SDK_BUILDER = Pattern.compile(
      "\\b(?:GetItemRequest|PutItemRequest|UpdateItemRequest|DeleteItemRequest|QueryRequest|"
          + "TransactWriteItemsRequest|TransactWriteItem|ConditionCheck|Put|Update|Delete)\\.builder\\s*\\(");
  private static final Pattern DIRECT_IO = Pattern.compile(
      "\\.\\s*(?:getItem|putItem|updateItem|deleteItem|query|transactWriteItems)\\s*\\(");
  private static final Pattern RAW_PLACEHOLDER = Pattern.compile("\"[^\"\\r\\n]*[#:][A-Za-z][^\"\\r\\n]*\"");

  @Test
  void allOrderDdbAdaptersDelegateRequestsToTheirCompanionMapper() throws IOException {
    for (Path path : mainSources()) {
      String source = Files.readString(path);
      if (!source.contains("DynamoDbClient") || !DIRECT_IO.matcher(source).find()) continue;
      String file = path.getFileName().toString();
      if (!(file.contains("Adapter") || file.contains("Repository") || file.equals("OrderStorageScopeServiceImplV1.java"))) continue;
      String mapper = file.equals("OrderStorageScopeServiceImplV1.java")
          ? "OrderStorageScopeDdbRequestMapper"
          : file.replace("DdbAdapterV1.java", "DdbRequestMapper").replace("Adapter.java", "DdbRequestMapper");
      assertTrue(source.contains(mapper + "."), path + " must use " + mapper);
      assertFalse(SDK_BUILDER.matcher(source).find(), path + " must not construct SDK requests");
    }
  }

  @Test
  void requestMappersHaveNoIoAndUseCanonicalPlaceholderConstants() throws IOException {
    for (Path path : mainSources()) {
      if (!path.getFileName().toString().endsWith("DdbRequestMapper.java")) continue;
      String source = Files.readString(path);
      assertFalse(source.contains("DynamoDbClient"), path + " must not depend on a DDB client");
      assertFalse(DIRECT_IO.matcher(source).find(), path + " must not execute IO");
      assertFalse(RAW_PLACEHOLDER.matcher(source).find(), path + " must use DdbTokens/DdbExpressions");
      assertFalse(source.contains("OrderQueueRetryServiceImplV1"), path + " must not depend on retry service");
    }
  }

  @Test
  void actionPoliciesRemainInsideTheirOwningAppModules() throws IOException {
    Path root = root();
    assertFalse(Files.readString(root.resolve("settings.gradle")).contains("order-prepare-policy-app"));
    assertFalse(Files.exists(root.resolve("order/app/order-prepare-policy-app")));
    Path burst = root.resolve("order/app/order-burst-prepare-app/src/main/java/com/memecommerce/order/app/burst/prepare/policy");
    assertTrue(Files.exists(burst.resolve("BurstPrepareProductOrderPolicy.java")));
    assertTrue(Files.exists(burst.resolve("BurstPrepareEmojiItemOrderPolicy.java")));
    assertTrue(Files.exists(root.resolve("order/app/order-prepare-app/src/main/java/com/memecommerce/order/app/prepare/policy/PrepareOrderPolicyImplV1.java")));
  }

  private static List<Path> mainSources() throws IOException {
    try (var paths = Files.walk(root().resolve("order/infra"))) {
      return paths.filter(path -> path.toString().replace('\\', '/').contains("/src/main/"))
          .filter(path -> path.toString().endsWith(".java")).toList();
    }
  }
  private static Path root() {
    Path path = Path.of(System.getProperty("user.dir")).toAbsolutePath();
    while (path != null && !Files.exists(path.resolve("settings.gradle"))) path = path.getParent();
    if (path == null) throw new IllegalStateException("workspace root not found");
    return path;
  }
}
