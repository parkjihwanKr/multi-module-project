package com.memecommerce.postAuth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.api.user.dto.UserRequestDto;
import com.memecommerce.api.user.service.UserServiceFactory;
import com.memecommerce.api.user.service.UserServiceV1;
import java.util.Map;

public class PostAuthenticationHandler implements RequestHandler<Map<String, Object>, Object> {

  private final UserServiceV1 userService;

  public PostAuthenticationHandler() {
    this.userService = UserServiceFactory.fromEnv();
  }

  // 테스트 전용
  PostAuthenticationHandler(UserServiceV1 userService) {
    this.userService = userService;
  }

  // #2 버킷 옛 아티팩트 참조 테스트
  @Override
  public Object handleRequest(Map<String, Object> event, Context context) {
    Map<String, Object> request
        = (Map<String, Object>) event.get("request");
    Map<String, String> userAttributes
        = (Map<String, String>) request.get("userAttributes");

    String providerUserId = (String) event.get("userName");
    String loginProvider = userAttributes.get("identities"); // provider 정보

    // 1. 로그인 성공 로그 적재 (예: CloudWatch, S3, DB 등)
    context.getLogger().log("Login success: " + providerUserId + ", provider: " + loginProvider);

    // 2. Cognito Identities info 추출
    String custom  = "custom:";
    String customEmail = userAttributes.get(custom+"email");
    String customName = userAttributes.get(custom+"name");
    String customPhoneNumber = userAttributes.get(custom+"phone_number");
    Integer customAge = Integer.parseInt(userAttributes.get(custom+"age"));
    String customAgeGroup = userAttributes.get(custom+"age_group");

    System.out.println(userAttributes.get("identities"));
    // 3. DynamoDB User 엔티티 저장
    UserRequestDto requestDto = getCustomUserDto(
        providerUserId, customAge, customPhoneNumber,
        customAgeGroup, customEmail, customName);
    userService.saveOne(requestDto);

    return event;
  }

  public UserRequestDto getCustomUserDto(
      String providerUserId, Integer customAge,
      String customPhoneNumber, String customAgeGroup,
      String customEmail, String customName){
    return UserRequestDto.builder()
        .providerUserId(providerUserId)
        .customAge(customAge)
        .customContact(customPhoneNumber)
        .customAgeGroup(customAgeGroup)
        .customEmail(customEmail)
        .name(customName)
        .build();
  }
}
