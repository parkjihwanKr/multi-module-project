package com.memecommerce.postConfirm;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostConfirmationEvent;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.http.WarmupHttp;
import com.memecommerce.postConfirm.generate.PubIdGenerator;
import com.memecommerce.postConfirm.parser.AttributesParser;
import com.memecommerce.postConfirm.record.ProviderIdentity;
import com.memecommerce.postConfirm.record.UserRecord;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.PutItemEnhancedRequest;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminUpdateUserAttributesRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AttributeType;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

@Slf4j
public class PostConfirmationHandler implements
    RequestHandler<CognitoUserPoolPostConfirmationEvent, CognitoUserPoolPostConfirmationEvent> {

  // === ENV ===
  private static final String TABLE
      = System.getenv().getOrDefault("USERS_TABLE", "memecommerce-users");
  private static final String TABLE_PK
      = System.getenv().getOrDefault("USERS_TABLE_PK", "sub");
  private static final String USER_POOL_ID
      = System.getenv().getOrDefault("USER_POOL_ID", "ap-northeast-2_xxxxx");
  private static final Region REGION
      = Region.of(System.getenv().getOrDefault(
          "AWS_REGION", "ap-northeast-2"));
  private static final String COGNITO_ISSUER
      = System.getenv().get("COGNITO_ISSUER");
  private static final String COGNITO_DOMAIN
      = System.getenv().get("COGNITO_DOMAIN");
  private static final String TOKEN_URL
      = System.getenv().get("TOKEN_URL");
  private static final String WARMUP_TOUCH_URL
      = System.getenv().getOrDefault("WARMUP_TOUCH_URL", "");

  private static final DynamoDbClient DDB = WarmupDdb.newClient(REGION); // ← 변경
  private static final DynamoDbEnhancedClient ENHANCED = DynamoDbEnhancedClient.builder()
      .dynamoDbClient(DDB).build();
  private static final DynamoDbTable<UserRecord> TABLE_REF =
      ENHANCED.table(TABLE, TableSchema.fromBean(UserRecord.class));

  private final CognitoIdentityProviderClient cognito =
      CognitoIdentityProviderClient.builder().region(REGION).build();

  private static final AtomicBoolean WARMED = new AtomicBoolean(false);

  private final PubIdGenerator pubIdGen = new PubIdGenerator.RandomPubIdGenerator();

  static {
    try {
      WarmupCore.base();

      // (1) OIDC discovery
      if (COGNITO_ISSUER != null && !COGNITO_ISSUER.isBlank()) {
        String base = COGNITO_ISSUER.endsWith("/") ? COGNITO_ISSUER : COGNITO_ISSUER + "/";
        WarmupHttp.touch(URI.create(base + ".well-known/openid-configuration"));
      }
      // (2) JWKS (Hosted UI 커스텀 도메인 기준)
      if (COGNITO_DOMAIN != null && !COGNITO_DOMAIN.isBlank()) {
        String dom = COGNITO_DOMAIN.endsWith("/") ? COGNITO_DOMAIN.substring(0, COGNITO_DOMAIN.length()-1) : COGNITO_DOMAIN;
        WarmupHttp.touch(URI.create(dom + "/oauth2/jwks"));
      }
      // (3) Token endpoint
      if (TOKEN_URL != null && !TOKEN_URL.isBlank()) {
        WarmupHttp.touch(URI.create(TOKEN_URL));
      }
      // (4) DDB 경로 예열
      WarmupDdb.warmup(DDB, TABLE, TABLE_PK);
      // (5) (옵션) 커스텀 터치
      if (!WARMUP_TOUCH_URL.isBlank()) {
        WarmupHttp.touch(URI.create(WARMUP_TOUCH_URL));
      }
      WARMED.set(true);
      log.info("[PostConfirm] static warmup OK");
    } catch (Throwable t) {
      log.debug("[PostConfirm] static warmup skipped: {}", t.toString());
    }
  }

  @Override
  public CognitoUserPoolPostConfirmationEvent handleRequest(
      CognitoUserPoolPostConfirmationEvent event, Context context) {

    // 0) 비정상 호출 빠른 리턴 (NPE 방지)
    if (event == null || event.getTriggerSource() == null ||
        !event.getTriggerSource().startsWith("PostConfirmation_") ||
        event.getRequest() == null || event.getRequest().getUserAttributes() == null) {
      log.info("[PostConfirm] warmup or non-PostConfirmation call. fast-return.");
      return event;
    }

    long t0 = System.nanoTime();

    // 1) 기존 로직: 속성 추출
    Map<String, String> attrs = event.getRequest().getUserAttributes();
    String trigger = event.getTriggerSource();
    log.info("trigger={}, attrs={}", trigger, attrs);

    String identitiesJson = attrs.get("identities");
    String sub = attrs.get("sub");
    String email = attrs.get("email");

    if (sub == null || sub.isBlank()) {
      log.info("[PostConfirm] missing sub. skip.");
      return event;
    }

    ProviderIdentity id;
    try {
      id = AttributesParser.parsePrimaryIdentity(identitiesJson);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
    String userId = id != null ? id.providerUserId() : null;
    String provider = id != null ? id.providerName() : null;
    Long now = id != null ? id.dateCreatedSec() : (System.currentTimeMillis()/1000);

    if (userId == null || userId.isBlank()) {
      log.info("[PostConfirm] missing provider userId. skip.");
      return event;
    }

    // User domain에서 하지 않는 이유 -> 얇은 구성의 핸들러의 목적
    UserRecord record = UserRecord.builder()
        .sub(sub)
        .id(userId)
        .email(email)
        .role("ROLE_USER")
        .provider(provider)
        .createdAtEpochSec(now)
        .lastLoginAt(now)
        .updatedAt(now)
        .pubId(pubIdGen.generate())
        .build();

    // 2) 멱등 저장 (attribute_not_exists)
    Expression notExists = Expression.builder()
        .expression("attribute_not_exists(#pk)")
        .expressionNames(java.util.Map.of("#pk", TABLE_PK))
        .build();

    long d_ms_0 = (System.nanoTime() - t0) / 1_000_000;
    try {
      TABLE_REF.putItem(PutItemEnhancedRequest.builder(UserRecord.class)
          .item(record)
          .conditionExpression(notExists)  // attribute_not_exists(#pk)
          .build());
    } catch (ConditionalCheckFailedException exists) {
      // 기존 레코드가 있을 때만 pubId 백필
      log.info("[PostConfirm] user exists. skip insert; sub={}", sub);
      Expression setIfMissingPubId = Expression.builder()
          .expression("attribute_not_exists(#p)")
          .expressionNames(Map.of("#p", "pubId"))
          .build();
    } catch (Exception e) {
      log.warn("[PostConfirm] persist failed: {}", e.toString());
    }
    long d_ms_1 = (System.nanoTime() - t0) / 1_000_000;
    log.info("ddb putItem done in {}ms", d_ms_1 - d_ms_0);

    long c_ms_0 = (System.nanoTime() - t0) / 1_000_000;
    adminUpdateCognitoTimed(sub, event.getUserName());
    long c_ms_1 = (System.nanoTime() - t0) / 1_000_000;
    log.info("adminUpdateCognitoTimed done in {}ms", c_ms_1 - c_ms_0);

    long ms = (System.nanoTime() - t0) / 1_000_000;
    log.info("[PostConfirm] done in {}ms", ms);
    return event;
  }

  private void adminUpdateCognitoTimed(String sub, String username) {
    AdminUpdateUserAttributesRequest req = AdminUpdateUserAttributesRequest.builder()
        .userPoolId(USER_POOL_ID)
        .username(username)
        .userAttributes(
            AttributeType.builder().name("email_verified").value("true").build(),
            AttributeType.builder().name("custom:role").value("ROLE_USER").build()
        ).build();
    cognito.adminUpdateUserAttributes(req);
  }
}
