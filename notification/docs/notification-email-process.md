# 비동기 이메일 예약 전달

## 처리 흐름

```text
EMAIL Outbox INSERT (PENDING)
  → EventBridge Pipes (EMAIL/PENDING 필터)
  → 이메일 전용 Standard SQS
  → NotificationEmailConsumeHandler
  → NotificationEmailApplicationServiceImplV1
  → 이메일 전달 계획 조건부 저장
  → SesEmailScheduler.scheduleIfAbsent
  → Scheduler 예약 등록/기존 내용 확인
  → 전달 계획 SCHEDULED + 원본 Outbox DONE 트랜잭션
  → 예약 시각에 AWS Scheduler가 SES SendEmail 직접 호출
```

Handler의 SQS 입력은 `{"notificationId":"<Outbox id>"}`이다. 수신자/본문은 신뢰된 DB에서 조회한다.
성공한 레코드는 ACK하고 실패한 레코드만 SQSBatchResponse로 반환한다.

## 모듈

- `:notification:adapters:lambda-email`: SQS 파싱, 부분 실패 응답, 배포 shadowJar
- `:notification:port:notification-email-port`: app 계약, 전달 계획, repository/outbound 계약
- `:notification:app:notification-email-app`: 예약 시각 결정, 전달 흐름 조립
- `:notification:infra:notification-email-infra`: DynamoDB 저장 및 platform SES adapter
- `:notification:wiring:notification-email-wiring`: Clock/클라이언트/환경변수 DI
- `:platform:aws:ses` → `:platform:aws:scheduler`: Scheduler universal target으로 SES 직접 호출

API Lambda가 이메일 wiring을 의존할 필요는 없다. 기존 다른 BC의 notification export 의존성 제거와 PaymentSucceeded 이벤트 생산 전환은 별도 작업이다.

## Outbox 생산 계약

기존 notification Outbox에 아래 값이 있는 INSERT를 생산한다.

| 필드 | 값 |
|---|---|
| id | 멱등성 키에서 파생한 고정 Outbox ID |
| status | PENDING |
| channel | EMAIL |
| channelTarget | 실제 수신 이메일 주소 |
| title | 이메일 제목 |
| message | 렌더링된 텍스트 본문 |
| scheduledAt | 선택, epoch milliseconds (DynamoDB N) |

기존 CreateNotificationOutboxCommand를 이용할 때 sourceDomain/sourceAggregateType/sourceAggregateId/eventType/category/targetKey/idempotencyKey/audienceType/senderAudienceType/severity도 지정한다.
결제 영수증 예시는 `eventType=PAYMENT_SUCCEEDED`, `category=PAYMENT`, `channel=EMAIL`, `idempotencyKey=EMAIL#<paymentEventId>`이다.
실제 결제 성공 경로에서 이 이벤트를 생성하는 연결, 사용자 이메일 조회, 영수증 템플릿 렌더링은 이 변경에 포함하지 않는다.

현재 Consumer는 Outbox의 title/message를 사용하는 텍스트 이메일을 처리한다. HTML 템플릿을 SQS 입력에서 받아 실행하지 않는다.

## 시간 및 상태

- Clock을 주입한다. 최초 준비 시 `sendAt = max(scheduledAt, now + 120초)`로 고정한다.
- 발신자, 수신자, 제목, 본문, 예약 이름/시각은 전달 테이블에 저장한다. 재시도 시 환경변수가 바뀌어도 기존 계획을 사용한다.
- Scheduler는 60초 정밀도이므로 등록 후 즉시 발송이 아니다. 실시간 웹 알림의 WebSocket 경로와 별개이다.
- 전달 상태 PENDING은 준비된 계획, SCHEDULED는 예약 등록 완료이다.
- Outbox DONE은 예약 등록 처리의 완료이다. 수신자 배달 완료가 아니다.
- SES 배달/반송/불만 이벤트를 통해 실제 전달 결과를 반영하는 경로는 별도 구성해야 한다.

## 중복과 장애

- 동일 Outbox ID의 계획은 조건부 PutItem으로 하나만 생성한다.
- 예약 이름은 Outbox ID의 SHA-256 기반이다. 동일 내용의 CreateSchedule clientToken도 고정한다.
- Scheduler 등록 응답 유실 시 GetSchedule로 기존 예약의 시각/대상/본문/상태를 확인한다. 같은 이름의 다른 내용은 실패 처리한다.
- 예약 등록 후 DB 완료 처리 실패는 SQS에서 재시도한다. 예약과 내용이 일치하면 등록을 반복하지 않고 완료 트랜잭션만 다시 수행한다.
- DB SCHEDULED 상태가 남아 있으므로 Scheduler의 자동 삭제 후에도 이미 처리된 메시지는 재예약하지 않는다. 이 테이블은 TTL 없이 보존한다.
- 예약 시각이 지난 뒤 DB는 아직 PENDING인데 Scheduler 예약도 없다면 이전 발송 여부를 단정할 수 없다. 중복을 막기 위해 시각을 바꿔 재예약하지 않고 Consumer DLQ로 보낸다. 최초 등록 장애가 오래 지속되는 경우도 이 정책을 적용하므로 운영자가 확인 후 재처리해야 한다.
- 실패 시 Outbox를 FAILED 최종 상태로 바꾸지 않는다. 원본 PENDING과 계획을 유지하여 재시도 가능하게 한다.
- Scheduler의 SES 호출은 최대 3회 재시도, 이벤트 수명 1시간이다. 외부 이메일 발송의 exactly-once는 보장하지 않는다.
- Consumer DLQ는 예약 등록 실패, Scheduler DLQ는 SES API 호출 실패, Pipes DLQ는 Stream 중계 실패를 보관한다.
- 각 DLQ에 CloudWatch Alarm을 구성한다. Slack/SNS 알람 액션은 별도 운영 연동이다.

## 빌드 및 패키징

```powershell
.\gradlew.bat :platform:aws:ses:test :notification:app:notification-email-app:test :notification:infra:notification-email-infra:test :notification:adapters:lambda-email:test :notification:adapters:lambda-email:shadowJar :notification:adapters:lambda-notification-stream-event:test :notification:adapters:lambda-notification-stream-event:shadowJar
```

새 이메일 JAR: `notification/adapters/lambda-email/build/libs/lambda-email-<version>-all.jar`
Handler: `com.memecommerce.notification.adapters.lambda.email.NotificationEmailConsumeHandler::handleRequest`

## 배포 순서

이 변경은 배포 가능한 파일을 제공하며 AWS에 자동 배포하지 않는다.

1. 같은 리전의 SES identity 검증/production access와 발신자 주소를 준비한다.
2. 새 이메일 JAR와 수정된 기존 Stream JAR를 artifact S3에 업로드한다.
3. `infra/cfn/notification/notification-email.yml`을 `PipeDesiredState=STOPPED`로 배포한다. 기존 notification stack의 NotificationOutboxTableName/NotificationOutboxTableArn/NotificationOutboxTableStreamArn 출력과 artifact 정보, FromEmailAddress/SesIdentityArn을 전달한다.
4. 전환 중 새 EMAIL 생산을 잠시 중지하고 기존 일반 큐의 EMAIL 작업이 남았는지 확인한다. 기존 Consumer가 FAILED로 만든 Outbox는 별도 확인 없이 자동 발송하지 않는다.
5. 기존 notification stack을 수정된 Stream artifact 및 `EmailDeliveryEnabled=true`로 업데이트한다. IN_APP는 기존 경로를 유지한다.
6. 이메일 stack의 Pipes를 RUNNING으로 변경하고 새 EMAIL 생산을 재개한다. TRIM_HORIZON은 보존 중인 Stream 레코드부터 읽으므로 테스트/과거 EMAIL도 검토한다.
7. 테스트 Outbox를 생성하여 수신 큐, 전달 테이블 SCHEDULED, Outbox DONE, Scheduler 예약 및 실제 SES 메일을 확인한다.

기존 Outbox DynamoDB 용량은 원래 템플릿 설정을 따른다. 새 전달 테이블은 PAY_PER_REQUEST이다.
운영 반영 전 CloudFormation 서버 검증/변경 세트, IAM 권한, SES 계정 한도, 실제 메일 수신을 확인해야 한다.

## 필요한 설정

CloudFormation이 Lambda 환경변수와 IAM 역할을 연결한다.

- NOTIFICATION_TABLE_OUTBOX_NAME
- NOTIFICATION_EMAIL_DELIVERY_TABLE_NAME
- NOTIFICATION_EMAIL_FROM_ADDRESS
- NOTIFICATION_EMAIL_SCHEDULER_ROLE_ARN
- NOTIFICATION_EMAIL_SCHEDULE_GROUP
- NOTIFICATION_EMAIL_SCHEDULER_DLQ_ARN

Consumer 역할은 이메일 큐 수신, 두 테이블의 필요한 읽기/쓰기, 이메일 그룹 예약 Create/Get 및 지정 Scheduler 역할 PassRole만 허용한다.
Scheduler 역할은 지정 SES identity의 SendEmail과 Scheduler DLQ 쓰기만 허용한다.
예약 Input/전달 테이블에는 이메일 개인정보가 들어가므로 IAM 조회 권한을 제한한다. Handler는 이메일 본문과 수신자를 로그에 기록하지 않는다.

참고: [Pipes](https://docs.aws.amazon.com/eventbridge/latest/userguide/eb-pipes-dynamodb.html), [SQS Lambda 설정](https://docs.aws.amazon.com/lambda/latest/dg/services-sqs-configure.html)
