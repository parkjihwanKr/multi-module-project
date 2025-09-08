package com.memecommerce.postConfirm;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostConfirmationEvent;
import com.memecommerce.postConfirm.parser.AttributesParser;
import com.memecommerce.postConfirm.record.ProviderIdentity;
import com.memecommerce.postConfirm.record.UserRecord;
import java.util.Map;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.PutItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminUpdateUserAttributesRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AttributeType;

public class PostConfirmationHandler implements
    RequestHandler<CognitoUserPoolPostConfirmationEvent, CognitoUserPoolPostConfirmationEvent> {

  private static final DynamoDbEnhancedClient ENHANCED =
      DynamoDbEnhancedClient.builder().dynamoDbClient(DynamoDbClient.create()).build();
  CognitoIdentityProviderClient cognitoClient = CognitoIdentityProviderClient.create();

  @Override
  public CognitoUserPoolPostConfirmationEvent handleRequest(
      CognitoUserPoolPostConfirmationEvent event, Context context) {

    // 0) 필요한 트리거만 처리 (첫 가입 확인)
    String trigger = event.getTriggerSource();
    Map<String, String> attrs = event.getRequest().getUserAttributes();
    getLogger(context, trigger);
    getLogger(context,"userAttributes : "+attrs);
    if (trigger == null || !trigger.startsWith("PostConfirmation_")) {
      getLogger(context, "[PostConfirm] Skip: trigger=" + trigger + "\n");
      return event;
    }

    // 1) 유저 속성 추출
    String emailVerified = attrs.get("email_verified");
    context.getLogger().log("emailVerified : "+emailVerified);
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
      getLogger(context, "[PostConfirm] Missing userId, provider, createdAt. Skip.\n");
      throw new RuntimeException(e);
    }

    // Cognito 표준 키들
    String sub = attrs.get("sub"); // 필수
    String email = attrs.get("email");

    if (sub == null || sub.isBlank()) {
      getLogger(context, "[PostConfirm] Missing sub. Skip.\n");
      return event;
    }

    if (userId == null || userId.isBlank()) {
      getLogger(context, "[PostConfirm] Missing userId. Skip.\n");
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
        .expression("attribute_not_exists(#pk) AND attribute_not_exists(#sk)")
        .expressionNames(
            Map.of("#pk", "userId", "#sk", "dataType"))
        .build();

    var schema = TableSchema.fromBean(UserRecord.class);
    var dbgMap = schema.itemToMap(record, true); // true = null 속성 제외
    getLogger(context, "[DEBUG] itemToMap = " + dbgMap + "\n");

    try {
      table.putItem(PutItemEnhancedRequest.builder(UserRecord.class)
          .item(record)
          .conditionExpression(notExists)
          .build());
    } catch (ConditionalCheckFailedException alreadyExists) {
      getLogger(context, "[PostConfirm] User already exists, skip insert: userId=" + userId + "\n");
    } catch (Exception e) {
      getLogger(context, "[PostConfirm][ERROR] Failed to persist user: " + e + "\n");
    }

    updateCognito(event, record.getRole());
    context.getLogger().log("updated attrs"+attrs);
    return event;
  }

  private void getLogger(Context context, String message){
    context.getLogger().log(message);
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
