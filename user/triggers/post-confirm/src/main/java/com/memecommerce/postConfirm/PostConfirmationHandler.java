package com.memecommerce.postConfirm;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostConfirmationEvent;
import com.memecommerce.postConfirm.parser.AttributesParser;
import com.memecommerce.postConfirm.record.ProviderIdentity;
import com.memecommerce.postConfirm.record.UserRecord;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.PutItemEnhancedRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminUpdateUserAttributesRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AttributeType;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

@Slf4j
public class PostConfirmationHandler implements
    RequestHandler<CognitoUserPoolPostConfirmationEvent, CognitoUserPoolPostConfirmationEvent> {

  private static final DynamoDbEnhancedClient ENHANCED =
      DynamoDbEnhancedClient.builder().dynamoDbClient(DynamoDbClient.create()).build();
  CognitoIdentityProviderClient cognitoClient = CognitoIdentityProviderClient.create();

  @Override
  public CognitoUserPoolPostConfirmationEvent handleRequest(
      CognitoUserPoolPostConfirmationEvent event, Context context) {
    long entire_time_0 = System.nanoTime();
    
    // 0) 필요한 트리거만 처리 (첫 가입 확인)
    String trigger = event.getTriggerSource();
    Map<String, String> attrs = event.getRequest().getUserAttributes();
    log.info("context={}, trigger ={}, userAttribute ={}",context, trigger, attrs);
    if (trigger == null || !trigger.startsWith("PostConfirmation_")) {
      log.info("[PostConfirm] Skip: trigger={}", trigger);
      return event;
    }

    // 1) 유저 속성 추출
    String emailVerified = attrs.get("email_verified");
    log.info("emailVerified : {}", emailVerified);
    String identitiesJson = attrs.get("identities");

    String userId = null;
    String provider = null;
    Long now = null;
    try {
      ProviderIdentity id
          = AttributesParser.parsePrimaryIdentity(identitiesJson);
      userId = id.providerUserId();
      provider = id.providerName();
      now = id.dateCreatedSec();
    } catch (Exception e) {
      log.info("[PostConfirm] Missing userId, provider, createdAt. Skip.\n");
      throw new RuntimeException(e);
    }

    // Cognito 표준 키들
    String sub = attrs.get("sub"); // 필수
    String email = attrs.get("email");

    if (sub == null || sub.isBlank()) {
      log.info("[PostConfirm] Missing sub. Skip.\n");
      return event;
    }

    if (userId == null || userId.isBlank()) {
      log.info("[PostConfirm] Missing userId. Skip.\n");
      return event;
    }

    UserRecord record = UserRecord.builder()
        .sub(sub)
        .email(email)
        .role("ROLE_USER")    // domain-user와 의존성이 없기에 하드 코딩
        .provider(provider)
        .id(userId)
        .createdAtEpochSec(now)
        .lastLoginAt(now)
        .build();

    DynamoDbTable<UserRecord> table =
        ENHANCED.table("memecommerce-users", TableSchema.fromBean(UserRecord.class));
    Expression notExists = Expression.builder()
        .expression("attribute_not_exists(#pk)")
        .expressionNames(Map.of("#pk", "sub"))
        .build();

    var schema = TableSchema.fromBean(UserRecord.class);
    var dbgMap = schema.itemToMap(record, true); // true = null 속성 제외
    log.info("[DEBUG] itemToMap = {}", dbgMap);

    try {
      table.putItem(PutItemEnhancedRequest.builder(UserRecord.class)
          .item(record)
          .conditionExpression(notExists)
          .build());
    } catch (ConditionalCheckFailedException alreadyExists) {
      log.info("[PostConfirm] User already exists, skip insert: userId=" + userId + "\n");
    } catch (Exception e) {
      log.info("[PostConfirm][ERROR] Failed to persist user: " + e + "\n");
    }

    updateCognito(event, record.getRole());
    log.info("updated attrs"+attrs);
    long entire_time_1 = System.nanoTime();
    log.info("callback execute time : "+(entire_time_1 - entire_time_0) / 1_000_000);
    return event;
  }

  private void updateCognito(
      CognitoUserPoolPostConfirmationEvent event, String role){
    String userPoolId
        = System.getenv().getOrDefault(
            "USER_POOL_ID","ap-northeast-2_GKkzDeHHd");
    String username = event.getUserName();

    AdminUpdateUserAttributesRequest updateRequest =
        AdminUpdateUserAttributesRequest.builder()
            .userPoolId(userPoolId)
            .username(username)
            .userAttributes(
                AttributeType.builder()
                    .name("email_verified")
                    .value("true")
                    .build(),
                AttributeType.builder()
                    .name("custom:role")
                    .value(role)
                    .build())
            .build();

    cognitoClient.adminUpdateUserAttributes(updateRequest);
  }
}
