package com.memecommerce.postConfirm;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostConfirmationEvent;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.http.WarmupHttp;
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
  private static final String TABLE = System.getenv().getOrDefault("USERS_TABLE", "memecommerce-users");
  private static final String TABLE_PK = System.getenv().getOrDefault("USERS_TABLE_PK", "sub");
  private static final String USER_POOL_ID = System.getenv()
      .getOrDefault("USER_POOL_ID", "ap-northeast-2_xxxxx");
  private static final Region REGION = Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));
  private static final String WARMUP_TOUCH_URL = System.getenv().getOrDefault("WARMUP_TOUCH_URL", "");

  // === DDB (재사용) ===
  private static final DynamoDbClient DDB = DynamoDbClient.create();
  private static final DynamoDbEnhancedClient ENHANCED = DynamoDbEnhancedClient.builder()
      .dynamoDbClient(DDB).build();
  private static final DynamoDbTable<UserRecord> TABLE_REF =
      ENHANCED.table(TABLE, TableSchema.fromBean(UserRecord.class));

  private final CognitoIdentityProviderClient cognito = CognitoIdentityProviderClient.create();

  private static final AtomicBoolean WARMED = new AtomicBoolean(false);

  // 테스트
  @Override
  public CognitoUserPoolPostConfirmationEvent handleRequest(
      CognitoUserPoolPostConfirmationEvent event, Context context) {

    // 0) 워밍업/비정상 호출 빠른 리턴 (NPE 방지)
    if (event == null || event.getTriggerSource() == null ||
        !event.getTriggerSource().startsWith("PostConfirmation_") ||
        event.getRequest() == null || event.getRequest().getUserAttributes() == null) {
      preWarm(context);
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

    ProviderIdentity id = null;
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

    UserRecord record = UserRecord.builder()
        .sub(sub)
        .email(email)
        .role("ROLE_USER")
        .provider(provider)
        .id(userId)
        .createdAtEpochSec(now)
        .lastLoginAt(now)
        .build();

    // 2) 멱등 저장 (attribute_not_exists)
    Expression notExists = Expression.builder()
        .expression("attribute_not_exists(#pk)")
        .expressionNames(java.util.Map.of("#pk", TABLE_PK))
        .build();

    try {
      TABLE_REF.putItem(PutItemEnhancedRequest.builder(UserRecord.class)
          .item(record)
          .conditionExpression(notExists)
          .build());
    } catch (ConditionalCheckFailedException exists) {
      log.info("[PostConfirm] user exists. skip insert; sub={}", sub);
    } catch (Exception e) {
      log.warn("[PostConfirm] persist failed: {}", e.toString());
    }

    long c_ms_0 = (System.nanoTime() - t0) / 1_000_000;
    adminUpdateCognitoTimed(sub, event.getUserName());
    long c_ms_1 = (System.nanoTime() - t0) / 1_000_000;
    // adminUpdateCognitoTimed done in 404ms
    log.info("adminUpdateCognitoTimed done in {}ms", c_ms_1 - c_ms_0);

    // [PostConfirm] done in 4264ms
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
    cognito.adminUpdateUserAttributes(req); // 실패/지연은 상위에서 타임박스 처리
  }

  /** 워밍업: 경량 CPU + DDB 메타 + (옵션) 외부 엔드포인트 비동기 터치 */
  private void preWarm(Context ctx) {
    if (WARMED.get()) return;
    try {
      WarmupCore.base();

      var ddbClient = WarmupDdb.newClient(REGION);
      WarmupDdb.warmup(ddbClient, TABLE, TABLE_PK);

      // (c) (선택) 외부 엔드포인트 한 번 톡 (비동기, 타임아웃 짧게)
      if (!WARMUP_TOUCH_URL.isBlank()) {
        WarmupHttp.touch(URI.create(WARMUP_TOUCH_URL));
      }

      WARMED.set(true);
      log.info("[PostConfirm] preWarm OK");
    } catch (Exception e) {
      log.debug("[PostConfirm] preWarm failed: {}", e.toString());
    }
  }
}
