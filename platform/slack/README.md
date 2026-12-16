# Slack 운영 알림

`platform:slack`은 관리형 Slack 연결의 운영 지침을 관리한다. Webhook 전송 코드나 주문 Lambda의 런타임 의존성을 추가하지 않는다. SNS 클라이언트가 필요한 공통 기능은 `platform:aws:sns`에서 관리한다.

Burst 주문 알림 경로는 다음과 같다.

```text
SQS DLQ → CloudWatch Alarm → 전용 SNS Topic
                              → Amazon Q Developer in chat applications → Slack
```

이 서비스의 이전 이름은 AWS Chatbot이며 CloudFormation 리소스 이름은 여전히 `AWS::Chatbot::SlackChannelConfiguration`이다. 별도 알림 Lambda, Secrets Manager, Incoming Webhook, 이메일 구독, `:notification` 모듈을 사용하지 않는다.

## 최초 연결

현재 생성된 비공개 `#dlq` 채널의 계정 권한·최초 OAuth·연결 전용 배포 스크립트는 [실제 연결 안내](../../scripts/slack/README.md)를 따른다.

1. Slack 워크스페이스와 관리자 알림 채널을 만든다.
2. [Amazon Q Developer in chat applications 콘솔](https://console.aws.amazon.com/chatbot/)에서 Slack 워크스페이스를 최초 승인한다. 채널 생성과 OAuth 승인은 사용자가 수행한다.
3. 콘솔에서 워크스페이스 ID를 확인하고 Slack 채널 링크에서 채널 ID를 확인한다. 비공개 채널이면 Amazon Q 앱을 채널에 초대한다.
4. `scripts/burst-order/deploy-burst-order.ps1`에 `-SlackWorkspaceId`와 `-SlackChannelId`를 함께 전달하거나 `SLACK_WORKSPACE_ID`, `SLACK_CHANNEL_ID` 환경 변수로 설정한다.
5. 배포 후 콘솔의 테스트 알림으로 채널 수신을 확인한다. 실제 DLQ 경보는 주문 큐를 소비하지 않는 별도 테스트 메시지로 검증하고 운영 메시지는 임의 삭제하지 않는다.

ID가 없으면 관리형 채널 연결만 생성하지 않는다. DLQ·CloudWatch Alarm·SNS Topic은 유지하지만 Slack에 실제 알림이 전달되는 상태는 아니다. 이메일과 Webhook URL은 필요하지 않다.

## 알림 범위

- Burst 준비 DLQ의 `ApproximateNumberOfMessagesVisible > 0`.
- `ORDER_PREPARE`, `ORDER_PUBLISH` 단계의 `TerminalFailures > 0`.
- 재고 소진·준비 용량 축소 감시 Lambda의 실행 오류.

CloudWatch Alarm 상태가 ALARM으로 전환될 때 SNS에 통지한다. DLQ에 메시지가 추가될 때마다 개별 알림이 발생하는 구조가 아니다. DLQ는 관리자 확인·원인 해결·멱등성 검증 후 재처리를 결정할 때까지 보존한다. 주문 payload·배송 정보는 SNS나 Slack으로 전달하지 않는다.

관리형 연결은 알림 전용 Lambda의 실행 비용·Webhook 관리·애플리케이션 재시도 코드를 없앤다. CloudWatch 알람·SNS·서비스 로그 등의 비용은 남는다. SNS에는 전달 재시도 정책이 있지만 Slack까지 모든 이벤트가 반드시 한 번 전달된다는 보장은 하지 않는다. 실제 연결 이후 테스트 알림과 전송 오류 로그를 확인한다.

IAM은 알림에 필요한 CloudWatch 조회와 해당 SNS Topic 속성 조회에 한정한다. 채널 guardrail은 CloudWatch 읽기 전용이며 사용자 역할을 요구하므로 기본 채널 역할로 운영 리소스를 변경하는 명령은 허용하지 않는다.

근거: [CloudFormation Slack 연결과 최초 승인](https://docs.aws.amazon.com/AWSCloudFormation/latest/TemplateReference/aws-resource-chatbot-slackchannelconfiguration.html), [관리형 서비스 요금](https://aws.amazon.com/chatbot/pricing/), [SNS 전달 재시도](https://docs.aws.amazon.com/sns/latest/dg/sns-message-delivery-retries.html).
