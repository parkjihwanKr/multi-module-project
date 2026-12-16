# 회원 이메일 인증과 결제 알림

## 회원 이메일 변경

세션 쿠키 `__Host-sessionId`와 허용된 Origin을 사용한다. 액세스 토큰과 refresh token은 서버 내부에서만 취급한다.

| 요청 | Body | 결과 |
|---|---|---|
| `PATCH /v1/users/me/email` | `{"email":"new@example.com"}` | Cognito가 새 주소에 인증 코드를 발송한다. |
| `POST /v1/users/me/email/verify` | `{"email":"new@example.com","code":"123456"}` | Cognito의 인증된 실제 주소를 확인한 뒤 회원 DB를 수정한다. |
| `POST /v1/users/me/email/resend` | 없음 | 이메일 인증 코드를 재발송한다. |

응답은 StandardResponse에 `status`와 `destination`을 담는다. 변경·재발송은 `VERIFICATION_REQUIRED`, 인증 완료는 `VERIFIED`다. 변경 대기 중에는 기존 회원 이메일을 유지한다. Cognito 인증 성공 후 DB 저장이 실패해도 같은 요청을 재시도하면 이미 인증된 주소를 확인해 DB 반영을 복구한다. DB 버전 충돌은 409로 응답한다.

`infra/cfn/user/auth.yml`에 `SesEmailIdentityArn`과 `SesFromEmail`을 모두 지정해야 Cognito가 SES 발신자를 사용한다. ARN을 비우면 Cognito 기본 발신자를 유지한다. SES identity 검증, Cognito 리전에서 지원하는 SES 리전 선택, 발송 권한과 sandbox 제한 해제는 실제 AWS 계정에서 준비해야 한다. 배포 역할에는 Cognito 이메일 서비스 연결 역할 생성 권한이 필요할 수 있다.

앱 클라이언트와 로그인 요청에 `aws.cognito.signin.user.admin` scope를 추가했다. 기존 로그인 세션은 로그아웃 후 다시 로그인해야 한다. `user.yml`에는 세 API의 Lambda·세션 Authorizer·DynamoDB/KMS 권한을 추가했다. 회원 Lambda는 기존 user adapters ArtifactKey를 사용한다.

Kakao의 email 속성 매핑은 유지했다. 다음 소셜 로그인에서 Cognito email이 Kakao 주소로 다시 매핑될 수 있다. 회원 DB에 인증 후 저장한 알림 수신 주소는 기존 로그인 흐름이 덮어쓰지 않으며 결제 메일은 이 DB 주소를 사용한다. Cognito 로그인 주소까지 영구적으로 독립시키려면 별도 연락처 속성 또는 IdP 매핑 정책 변경이 필요하다.

## 결제와 환불

```text
결제 상태 + Payment Outbox 저장 (금액·통화 스냅샷 포함)
→ 기존 Stream / SQS / PaymentEventApplicationServiceImplV1
→ 결제 후속 처리 또는 주문 환불 완료
→ Payment Outbox PROCESSING → DONE
→ 별도 EventBridge Pipes → SQS → ConsumePaymentNotificationHandler
→ Notification Outbox 생성
   결제 완료: EMAIL
   주문 취소·환불 최종 완료: IN_APP + EMAIL
→ IN_APP: 기존 Notification Stream / Consumer → Notification 저장
→ EMAIL: 기존 email Pipes / Consumer → SchedulerClient → SES
```

PG 취소 요청 시점에는 발송하지 않는다. PG 취소와 주문 환불이 모두 완료되면 취소·환불 안내 이메일 한 통과 인앱 알림을 만든다. 결제 API / Payment ApplicationService에 notification 모듈 의존성은 추가하지 않았다.

알림 Outbox 키는 `NOTIFICATION_SEND#PAYMENT#<원본 이벤트 ID>#<채널>`이다. 재시도는 기존 Outbox를 재사용하고 DONE을 PENDING으로 덮어쓰지 않는다. 환불 인앱 알림을 먼저 저장하므로 이메일 주소 조회나 발송 준비가 실패해도 인앱 알림을 처리할 수 있다. SQS 실패 항목만 재시도하며 한도를 초과하면 DLQ로 이동한다. 이는 알림 생성의 멱등성을 제공하며 외부 SES 발송의 exactly-once를 보장하지는 않는다.

현재 이메일 예약은 최초 준비 시각보다 최소 120초 이후다. 인앱 알림은 비동기 소비 후 조회 가능하며 WebSocket 전송을 새로 추가하지 않았다. 즉시 이메일 발송이 필요하면 Scheduler 대신 별도 SES 발송 소비자 설계가 필요하다.

## 배포 순서

1. Cognito 인증 설정과 로그인 scope, 회원 API JAR·user.yml을 배포한다.
2. Payment 이벤트 JAR를 갱신하여 새 Outbox에 amount/currency가 기록되게 한다.
3. 기존 Notification·email 소비 흐름과 `notification-email.yml`을 구성한다. 이메일 전용 Pipes를 활성화하면서 기존 Notification Stream Lambda의 `NOTIFICATION_EMAIL_DELIVERY_ENABLED=true`를 설정한다. IN_APP은 기존 소비자가 계속 처리한다.
4. `:notification:adapters:lambda-payment-email:shadowJar` 결과를 업로드하고 `notification-payment-email.yml`을 배포한다. 원본 Payment Outbox Stream ARN, 회원 테이블, Notification Outbox 테이블을 전달한다.
5. 금액·통화가 없는 과거 이벤트를 먼저 배출하거나 보완한 후 신규 결제 Pipes의 `PipeDesiredState=RUNNING`을 설정한다. TRIM_HORIZON은 최대 24시간 보존된 Stream을 읽으므로 과거 DONE도 대상이 될 수 있다. 통화 없는 기존 결제 기록은 금융 상태 처리를 막지 않지만 알림 소비에서는 실패하므로 보완 후 DLQ 재처리가 필요하다.
6. 결제 성공, 주문 환불, 중복 메시지, 잘못된 주소, 실패 재처리와 두 DLQ 알람을 실제 AWS에서 확인한다. 현재 템플릿 알람에는 외부 알림 대상 ARN을 지정하지 않았다.

코드와 템플릿만 작성했으며 실제 계정에 배포하거나 이메일을 발송하지 않았다.

공식 참고: [Cognito 이메일 속성 변경](https://docs.aws.amazon.com/cognito-user-identity-pools/latest/APIReference/API_UpdateUserAttributes.html), [IdP 속성 매핑](https://docs.aws.amazon.com/cognito/latest/developerguide/cognito-user-pools-specifying-attribute-mapping.html), [Pipes 입력 변환](https://docs.aws.amazon.com/eventbridge/latest/userguide/eb-pipes-input-transformation.html).
