# Scheduler를 통한 SES 예약 발송

Gradle 경로: `:platform:aws:ses`

기존 `:platform:aws:scheduler`의 `SchedulerClients.scheduler()`를 재사용한다.
Scheduler가 universal target `arn:aws:scheduler:::aws-sdk:sesv2:sendEmail`을 통해 SES를 직접 호출한다.
SES SDK, notification 도메인 또는 별도 SchedulerClients 구현은 포함하지 않는다.

```groovy
implementation project(":platform:aws:ses")
```

```java
SesEmailScheduler scheduler = new SesEmailScheduler(
    SchedulerClients.scheduler(), Clock.systemUTC(),
    "arn:aws:iam::123456789012:role/ses-scheduler",
    "notification-email",
    "arn:aws:sqs:ap-northeast-2:123456789012:email-dlq");
ScheduleEmailResult result = scheduler.schedule(ScheduleEmailCommand.of(
    "payment-receipt-event-001", sendAt,
    SendEmailCommand.of("receipt@example.com", "customer@example.com", "결제 완료",
        "결제가 완료되었습니다.", "<p>결제가 완료되었습니다.</p>")));
String scheduleArn = result.getScheduleArn();
```

- 실행할 Instant를 기준으로 일회성 `at(...)` 예약을 등록하고 완료 후 자동 삭제한다. 소수 초는 버린다.
- Scheduler는 60초 정밀도이다. 즉시 발송 또는 초 단위 실시간 전달용으로 사용하지 않는다.
- 결과는 예약 등록 ARN이며 SES 메시지 ID나 실제 발송/배달 완료가 아니다.
- 이름/그룹은 영문, 숫자, _, ., -로 1~64자이다. 동일 이벤트는 동일 이름을 사용한다.
- 동일 그룹/이름/시각/본문의 재시도에는 동일 clientToken을 사용한다. 기존 예약 수정은 별도 UpdateSchedule 처리가 필요하다.
- `scheduleIfAbsent(...)`는 GetSchedule로 동일 내용의 기존 예약을 확인해 재사용한다. 호출 역할에 `scheduler:GetSchedule`도 필요하다.
- 예약 시각이 지났고 기존 예약을 찾을 수 없으면 중복 발송 방지를 위해 재등록하지 않는다. 상위 Consumer는 DLQ와 전달 이력을 확인해 복구한다.
- 플랫폼 오류는 `GlobalCustomException`으로 전달한다. 예약 요청 실패는 `EMAIL_SCHEDULE_FAILED`, 내용 충돌은 `EMAIL_SCHEDULE_CONFLICT`, 지난 예약의 재등록 차단은 `EMAIL_SCHEDULE_EXPIRED`이다. AWS SDK 원인 예외와 상태 코드는 `getCause()`로 확인한다. Consumer는 예외를 성공 처리하지 않고 기존 SQS 재시도 흐름을 유지한다.
- 자동 삭제 후 재생성까지 막지는 않는다. 상위 Outbox에서 영속 멱등성 상태를 관리한다. 대상 재시도로 중복 이메일이 발생할 수 있다.
- 텍스트 전용은 `SendEmailCommand.text(...)`, HTML 전용은 `html(...)`이다. `of(...)`의 사용하지 않는 본문은 빈 문자열이며 모든 필드는 null을 허용하지 않는다.
- 주소는 표시 이름 없는 단일 이메일 주소이다. HTML 이스케이프와 템플릿 렌더링은 호출자 책임이다.
- 리전은 기존 SchedulerClients 정책에 따라 AWS_REGION, 기본 ap-northeast-2이다.
- 예약 그룹과 Standard SQS DLQ는 미리 생성한다.
- 호출 역할: `scheduler:CreateSchedule`, 대상 실행 역할에 대한 `iam:PassRole` 권한.
- 대상 실행 역할: `scheduler.amazonaws.com` 신뢰, `ses:SendEmail`, DLQ의 `sqs:SendMessage` 권한.
- SES 발신자 identity를 같은 리전에서 검증한다. Sandbox에서는 수신자 검증 또는 simulator가 필요하다.
- 대상 호출 재시도는 최대 3회, 이벤트 수명 1시간이다. 실패는 DLQ로 전달하며 재처리는 별도 구성한다.
- 본문/수신자 정보는 예약 Input에 저장되므로 예약 조회 IAM 권한을 제한한다.
- SES 배달/반송 이벤트, SQS Consumer, AWS 리소스 배포는 이 모듈 밖에서 구성한다.

검증: `./gradlew :platform:aws:ses:test :platform:aws:ses:build`
테스트는 SchedulerClient를 mock 처리하며 실제 예약이나 이메일을 생성하지 않는다.

참고: [AWS Scheduler SES 직접 호출](https://aws.amazon.com/blogs/compute/scheduling-email-campaigns-at-scale-with-amazon-eventbridge-scheduler/), [예약 정밀도](https://docs.aws.amazon.com/scheduler/latest/UserGuide/schedule-types.html)
