package com.memecommerce.postConfirm;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostConfirmationEvent;
import com.memecommerce.postConfirm.record.UserRecord;
import java.time.Instant;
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
    // Cognito 표준 키들
    String userId = attrs.get("sub"); // 필수
    String email = attrs.get("email");
    String phoneNumber = attrs.get("phone_number");
    String name = firstNonBlank(attrs.get("name"), attrs.get("given_name"));
    // 외부 IdP 이름(카카오) 힌트: event.getUserName()가 "KAKAO_xxx" 형태일 수 있음
    String provider = inferProvider(event.getUserName());

    Instant now = Instant.now();

    if (userId == null || userId.isBlank()) {
      getLogger(context, "[PostConfirm] Missing sub(userId). Skip.\n");
      return event;
    }

    UserRecord record = UserRecord.builder()
        .userId(userId)
        .email(email)
        .phoneNumber(phoneNumber)
        .name(name)
        .provider(provider)
        .createdAtEpochSec(now.getEpochSecond())
        .build();

    String tableName = "memecommerce-users";

    DynamoDbTable<UserRecord> table =
        ENHANCED.table(tableName, TableSchema.fromBean(UserRecord.class));
    Expression notExists =
        Expression.builder()
            .expression("attribute_not_exists(#pk)")
            .expressionNames(Map.of("#pk", "userId"))
            .build();

    try {
      table.putItem(PutItemEnhancedRequest.builder(UserRecord.class)
          .item(record)
          .conditionExpression(notExists)
          .build());
      getLogger(context, "[PostConfirm] Created user item: table=" + tableName + ", userId=" + userId + "\n");
    } catch (ConditionalCheckFailedException alreadyExists) {
      getLogger(context, "[PostConfirm] User already exists, skip insert: userId=" + userId + "\n");
    } catch (Exception e) {
      getLogger(context, "[PostConfirm][ERROR] Failed to persist user: " + e + "\n");
    }

    return event;
  }

  private static String firstNonBlank(String a, String b) {
    if (a != null && !a.isBlank()) return a;
    if (b != null && !b.isBlank()) return b;
    return null;
  }

  private static String inferProvider(String userNameFromEvent) {
    if (userNameFromEvent == null) return "UNKNOWN";
    // 예: "KAKAO_1234567890" / "Google_abcdef"
    int idx = userNameFromEvent.indexOf('_');
    if (idx > 0) {
      return userNameFromEvent.substring(0, idx).toUpperCase();
    }
    return "UNKNOWN";
  }

  private void getLogger(Context context, String message){
    context.getLogger().log(message);
  }
}
