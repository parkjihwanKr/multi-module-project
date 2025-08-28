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

public class PostConfirmationHandler implements
    RequestHandler<CognitoUserPoolPostConfirmationEvent, CognitoUserPoolPostConfirmationEvent> {

  private static final DynamoDbEnhancedClient ENHANCED =
      DynamoDbEnhancedClient.builder().dynamoDbClient(DynamoDbClient.create()).build();

  @Override
  public CognitoUserPoolPostConfirmationEvent handleRequest(
      CognitoUserPoolPostConfirmationEvent event, Context context) {

    // 0) 필요한 트리거만 처리 (첫 가입 확인)
    String trigger = event.getTriggerSource();
    getLogger(context, trigger);
    getLogger(context,"userAttributes : "+event.getRequest().getUserAttributes());
    if (trigger == null || !trigger.startsWith("PostConfirmation_")) {
      getLogger(context, "[PostConfirm] Skip: trigger=" + trigger + "\n");
      return event;
    }

    // 1) 유저 속성 추출
    Map<String, String> attrs = event.getRequest().getUserAttributes();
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
      getLogger(context, "provider : "+provider+
          " userId : "+userId + " createdAt : "+now + " lastLoginAt : "+now);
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
        .userId(userId)
        .email(email)
        .dataType("USER")
        .role("USER")
        .provider(provider)
        .sub(sub)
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

    getLogger(context, "[DEBUG] userId="+record.getUserId()
        +", dataType="+record.getDataType()+"\n");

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

    return event;
  }

  private void getLogger(Context context, String message){
    context.getLogger().log(message);
  }
}
