[aws-infrastructure.md](https://github.com/user-attachments/files/36536026/aws-infrastructure.md)
# 백엔드 AWS 인프라 구성과 사용 목적

MeMeowHub 백엔드는 API Gateway와 Lambda로 도메인 API를 제공한다. 주문·결제·재고·카탈로그처럼 정합성이 필요한 상태는 DynamoDB에 저장하고, 도메인 사이의 후속 작업은 Streams, SQS, EventBridge로 연결한다. 파일은 S3에 저장하고 공개 파일과 JSON은 CloudFront를 통해 전달한다. Cognito는 소셜 로그인을 처리하고, 앱 세션은 별도 저장소에서 검증한다.

이 문서는 백엔드 저장소의 CloudFormation 선언, 배포 스크립트와 애플리케이션 코드를 기준으로 한다. 프런트엔드 정적 배포는 별도 저장소의 워크플로를 참고했다. 표의 조건부·대체 구성과 리소스 수는 템플릿 기준이며, AWS 계정에서 실행 중인 스택과 실제 설정은 별도로 확인한다. [CloudFormation 템플릿](../infra/cfn/) · [배포 스크립트](../scripts/) · [프런트엔드 저장소](https://github.com/parkjihwanKr/multi-module-project-front)

## API와 컴퓨팅

### Amazon API Gateway HTTP API

`Api`는 도메인별 HTTP 진입점을 만들고, `Route`는 메서드와 경로를 `Integration`에 연결한다. Integration이 업무 Lambda를 호출하거나 요청을 지정된 대상으로 전달한다. `Stage`는 API의 배포 단위를 관리하며, `DomainName`과 `ApiMapping`은 공용 API 호스트에서 도메인별 기본 경로를 해당 API에 연결한다. 일부 도메인은 기존 커스텀 도메인을 파라미터로 받아 Mapping만 만든다.

보호 경로에는 REQUEST 타입 Lambda Authorizer를 연결한다. `SessionAuthorizer`가 세션 쿠키를 확인하고 유효할 때만 사용자 식별자와 역할 등을 업무 Lambda로 전달한다. 업무 Lambda는 이 정보를 사용해 주문 소유권, 관리자 권한처럼 리소스별 접근 조건을 판단한다. [User HTTP API](../infra/cfn/user/user.yml) · [Order HTTP API](../infra/cfn/order/order.yml) · [세션 인증 흐름](review-notes.md#5-cognito-로그인과-서버-세션-인가)

User HTTP API의 Authorizer 결과 TTL은 900초다. 프런트엔드는 `GET /v1/users/me`로 로그인 상태를 확인하고, 토큰 갱신이 필요할 때 `POST /v1/auth/refresh`를 호출한다. 900초는 API Gateway 인가 결과 캐시 설정이며, 세션 레코드 만료는 세션 저장소와 Authorizer에서 처리한다. [User API와 인가 설정](../infra/cfn/user/user.yml) · [로그인과 요청 인가](backend-flows.md#로그인과-요청-인가)

### AWS Lambda와 Application Auto Scaling

HTTP 핸들러, DynamoDB Streams 발행기, SQS 소비자, 만료·복구 워커를 각각 Lambda로 운영할 수 있게 구성했다. 함수별로 메모리, 타임아웃, 실행 역할, 입력 이벤트를 지정한다. `Version`은 배포 결과를 버전으로 고정하고 `Alias`는 API나 운영 구성이 참조할 이름을 제공한다. `Permission`은 Gateway, Cognito, EventBridge 등 호출 주체의 함수 호출 권한을 부여한다. `EventSourceMapping`은 Streams 또는 SQS의 배치 전달을 연결하며, `EventInvokeConfig`는 해당 함수의 Lambda 비동기 호출 설정을 관리한다. 공통 라이브러리를 분리한 함수는 `LayerVersion`을 사용한다.

일부 Java Lambda에는 SnapStart를 설정해 실행 환경 초기화 비용을 줄이는 구성이 있다. 상품 상세·목록과 일부 폭주 주문·결제 경로에는 Application Auto Scaling의 대상과 정책을 정의해 Lambda 별칭의 사전 준비 동시성을 조정한다. 공용 Platform 스택에는 대상 함수의 Provisioned Concurrency를 변경하는 운영 Lambda가 있으며 템플릿 조건에 따라 생성된다. [상품 Lambda와 확장 정책](../infra/cfn/product/product.yml) · [폭주 주문](../infra/cfn/order/burst-order.yml) · [폭주 결제](../infra/cfn/payment/burst-payment.yml) · [Platform 운영](../infra/cfn/platform.yml)

공통 Java Lambda 패키징은 함수 코드와 라이브러리를 함수 ZIP의 `lib/`에, 분리한 AWS 라이브러리를 Layer ZIP의 `java/lib/`에 넣는다. General Order 수동 배포와 Best Practice는 각각 한 SDK Layer를 여러 함수가 참조하는 구성을 제공한다. 모듈별 CI와 수동 배포에서 참조하는 ZIP 키 및 Layer 범위는 사용한 템플릿으로 확인한다. [공통 Gradle 패키징](../gradle/lambda-layer.gradle) · [ZIP·Layer 배포 실측](lambda-layer-zip-deployment-comparison.md#실제-크기-비교)

## 인증, 암호화, 접근 권한

| 인프라 | 프로젝트에서 맡은 역할 |
| --- | --- |
| Amazon Cognito User Pool | Kakao OIDC 소셜 로그인을 중계한다. User Pool Client가 OAuth 클라이언트와 콜백을 설정하고 User Pool Domain이 로그인 엔드포인트를 제공한다. 콜백 Lambda가 authorization code를 토큰으로 교환해 앱 사용자와 서버 세션을 연결한다. [Auth 템플릿](../infra/cfn/user/auth.yml) |
| DynamoDB Session 테이블 | 세션 ID의 해시, 만료 시각, 사용자 정보, 암호화한 refresh token을 보관한다. Authorizer는 캐시 미스 시 세션 인덱스에서 인증에 필요한 필드를 조회한다. TTL은 만료 레코드 정리에 사용하고, 요청의 만료 여부는 Authorizer에서 검사한다. [Session 템플릿](../infra/cfn/session/session.yml) · [인증 구현 노트](review-notes.md#5-cognito-로그인과-서버-세션-인가) |
| AWS KMS | Cognito refresh token을 서버에 저장할 때 암호화한다. 갱신·폐기 흐름에서 원문 토큰이 필요할 때 복호화한다. 세션 스택이 고객 관리형 키와 별칭을 선언하고 자동 키 회전을 설정한다. [KMS 구현 검토](review-notes.md#6-aws-kms-자동-키-회전과-세션-토큰) |
| AWS IAM | Lambda, Scheduler, Pipes, Bedrock 등이 담당 리소스에 접근하도록 역할과 정책을 부여한다. GitHub Actions의 CloudFormation 배포 역할과 S3 아티팩트 역할도 분리한다. `Group`과 `UserToGroupAddition`은 배포 템플릿에 선언된 IAM 사용자 권한 할당에 쓰인다. [배포 IAM](../infra/cfn/gitaction/cfn.yml) · [아티팩트 IAM](../infra/cfn/gitaction/artifact.yml) |
| Amazon Route 53 및 AWS Certificate Manager | 일부 API와 Cognito 커스텀 도메인용 DNS 레코드를 선언한다. HTTPS 인증서는 기존 ACM 인증서 ARN을 파라미터로 받는 구성이 있다. 기존 Hosted Zone과 인증서는 해당 스택의 배포 입력이다. [User DNS 및 인증서](../infra/cfn/user/user.yml) · [Cognito 커스텀 도메인](../infra/cfn/user/auth.yml) |

## 데이터 저장과 비동기 처리

### Amazon DynamoDB

도메인별 테이블에 원본 상태를 보관한다. Product는 상품·검수 상태, Inventory는 옵션별 수량, Reservation은 주문 점유, Payment는 결제 처리, CommerceCatalog는 목록과 검색에 쓰이는 상품 요약을 저장한다. GSI는 각 도메인이 자주 사용하는 상태·소유자·세션 ID·재시도 시각 같은 조회 조건을 지원한다. TTL은 세션과 예약 등 필요한 항목에 적용한다. 템플릿별로 온디맨드 또는 프로비저닝 모드를 설정하며, 비용 최적화 템플릿에서는 일부 공유 테이블과 인덱스의 용량 방식을 바꾼다. [재고](../infra/cfn/inventory/inventory.yml) · [예약](../infra/cfn/reservation/reservation.yml) · [카탈로그](../infra/cfn/commercecatalog/commerce.catalog.yml) · [주문 구성 비교](../order/docs/burst-emoji-item-order-comparison.md)

### DynamoDB Streams와 Outbox

도메인 변경 이후 이벤트를 발행해야 하는 흐름에서는 원본 변경과 Outbox 레코드를 함께 저장한다. Streams가 Outbox 변경을 전달하면 발행 Lambda 또는 Pipes가 다음 큐로 보낸다. 예를 들어 Product 승인 이벤트로 CommerceCatalog 조회 데이터를 갱신하고, 재고 변경 이벤트로 판매 상태를 동기화한다. 소비 코드는 저장된 이벤트 상태나 조건부 쓰기를 활용해 재전달을 처리한다. [상품과 카탈로그](../infra/cfn/product/product.yml) · [카탈로그 소비자](../infra/cfn/commercecatalog/commerce.catalog.yml) · [재고 상태 처리](../product/docs/inventory-stock-status.md)

### Amazon SQS와 DLQ

접수와 처리 속도가 다른 주문, 재고, 파일, 알림 작업을 큐에 넣는다. 소비 Lambda는 배치 단위로 처리한다. 주문 준비에는 FIFO를 사용하고, 재시도 한도를 소진한 메시지는 원본 큐별 DLQ에 보관한다. 일부 이모지 주문 구성의 DLQ 소비자는 실패 메시지와 기존 주문 저장 결과를 대조한다. 주문 Outbox의 DynamoDB Streams 재시도를 소진한 호출은 별도 실패 큐에 메타데이터를 전달한다. [General Order 템플릿](../infra/cfn/order/order.yml) · [이모지 주문 재전달 비교](../order/docs/burst-emoji-item-order-comparison.md)

### Amazon EventBridge

| 기능 | 프로젝트에서 맡은 역할 |
| --- | --- |
| EventBridge Rules | 재고 예약 만료 검사, 주문·결제 재발행 및 재시도 복구, 챗봇 동기화, 타임세일 준비 같은 작업에 주기 또는 이벤트 규칙을 연결한다. [예약](../infra/cfn/reservation/reservation.yml) · [결제](../infra/cfn/payment/payment.yml) · [챗봇](../infra/cfn/chatbot/chatbot.yml) |
| EventBridge Scheduler | 프로모션 처리, 밈 공개 스냅샷, 타임세일 상태 확인을 예약한다. 카탈로그 승인 후 판매 시작·종료·보존기한 만료 작업과 발송 예정 이메일은 애플리케이션에서 예약을 동적으로 생성한다. `ScheduleGroup`은 관련 예약의 관리 및 권한 범위를 묶는다. [프로모션](../infra/cfn/promotion/promotion.yml) · [카탈로그 판매 예약 구현](../commerce-catalog/infra/commerce-catalog-consumer-event-infra/src/main/java/com/memecommerce/commerce/catalog/infra/consumer/event/schedule/CommerceCatalogSaleScheduleRegistrationService.java) · [이메일 예약](../notification/docs/notification-email-process.md) |
| EventBridge Pipes | DynamoDB Streams에서 지정된 Outbox 이벤트를 골라 처리 큐로 전달한다. 이메일 예약용 Outbox, 결제 완료 알림, Normal·Burst 결제 이벤트를 이용한 타임세일 재평가가 이 경로를 사용한다. [이메일 파이프](../infra/cfn/notification/notification-email.yml) · [결제 알림 파이프](../infra/cfn/notification/notification-payment-email.yml) · [타임세일 제어](../infra/cfn/promotion/time-sale-routing.yml) |

### 정산과 아카이브

- **정산** — Settlement 스택은 주문 이벤트의 DynamoDB Stream을 소비해 정산 원장을 반영한다. 주문 HTTP API와 기존 세션 Authorizer에 판매자·관리자 정산 조회, 정책 동의와 수동 지급 처리 경로를 연결한다. [Settlement 템플릿](../infra/cfn/settlement/settlement.yml)
- **회원 탈퇴** — User 스택은 Scheduler로 준비 Lambda와 아카이브 Lambda를 실행한다. 준비한 작업은 User Withdrawal Jobs 테이블에 기록하고, 워커는 전용 S3 버킷에 회원 탈퇴 스냅샷을 보관한다. [User 템플릿](../infra/cfn/user/user.yml)
- **거래 기록** — 별도의 거래 기록 아카이브 스택은 Order·Payment·Promotion 원본 테이블을 입력받아 비공개 S3와 DynamoDB 카탈로그를 구성한다. 기본값은 `COPY` 및 스케줄 비활성이다. `MOVE`에서는 S3 저장을 확인한 뒤 조건부 트랜잭션으로 카탈로그 기록과 원본 삭제를 처리한다. [거래 기록 아카이브 템플릿](../infra/cfn/trade-record-archive/trade-record-archive.yml) · [보존 정책과 배포 절차](trade-record-archive.md)

## 파일, 정적 응답, 검색

### Amazon S3와 Amazon CloudFront

File 스택의 S3 버킷은 파일 바이트를 보관한다. API가 업로드용 Presigned URL을 발급하면 브라우저가 S3로 직접 업로드한다. DynamoDB는 파일 메타데이터와 후속 작업 상태를 저장한다. 공개 이미지용 CloudFront 배포는 Origin Access Control을 통해 S3 오리진에 접근하고, 파일 템플릿의 버킷 정책이 해당 접근 권한을 구성한다. Public JSON 스택은 프로모션 매니페스트와 밈 스냅샷 등의 JSON을 전달할 별도 S3 오리진과 CDN을 정의한다. 배포용 S3 버킷과 챗봇 문서 S3 버킷은 각각 Lambda 아티팩트 전달과 검색 문서 저장에 쓰인다. [File 스택](../infra/cfn/file/file.yml) · [Public JSON](../infra/cfn/public-json/public-json.yml) · [아티팩트 역할](../infra/cfn/gitaction/artifact.yml)

프런트엔드 정적 자산은 별도 저장소의 `.github/workflows/deploy-prod-frontend.yml`에서 S3에 업로드하고 CloudFront로 제공한다. 운영 워크플로는 `index.html`에 `no-store`를 지정하고, 정적 자산은 장기 캐시로 업로드한다. 파일 CDN과 Public JSON CDN은 백엔드 템플릿에서 관리한다. [프런트엔드 저장소](https://github.com/parkjihwanKr/multi-module-project-front) · [백엔드 파일 CDN](../infra/cfn/file/file.yml) · [Public JSON CDN](../infra/cfn/public-json/public-json.yml)

### Amazon Bedrock과 Amazon S3 Vectors

고객센터 챗봇은 가이드 문서를 S3에 저장한다. Bedrock Knowledge Base가 해당 문서를 수집하고 임베딩해 S3 Vectors 인덱스에 저장한다. 챗봇은 `RetrieveAndGenerate`로 검색한 문서에 근거해 답변을 생성한다. 상품 검색은 별도 Knowledge Base와 인덱스를 쓰며, `TITLE` 상품명 후보는 DynamoDB 후보와 합쳐 문자 2·3-gram 자카드 등으로 검증한다. `RECOMMENDATION` 문서는 자연어 추천에 쓰이고 검색된 후보는 최신 카탈로그의 공개 상태와 옵션을 대조한다. 두 S3 Vectors 인덱스는 `cosine` 설정을 사용한다. [고객센터 지식 기반](../infra/cfn/chatbot/chatbot.yml) · [상품 지식 기반](../infra/cfn/chatbot/commerce-catalog-kb.json) · [상품 검색과 추천 설계](../commerce-catalog/docs/catalog-vector-search-design.md)

## 알림, 관측, 배포

| 인프라 | 프로젝트에서 맡은 역할 |
| --- | --- |
| Amazon SES | 이메일 발송을 담당한다. 알림 소비자가 발송 시각을 Scheduler에 등록하면 그 시각에 Scheduler가 SES `SendEmail`을 호출한다. 이메일 발송 기록은 전달 테이블에 남긴다. Cognito 사용자 검증 이메일에서 SES 발신자를 사용하도록 설정할 수 있다. [SES 예약 경로](../platform/aws/ses/README.md) · [이메일 알림과 Cognito 발신자 설정](../notification/docs/payment-email-and-user-verification.md) |
| Amazon CloudWatch와 CloudWatch Logs | API·Lambda 로그와 함께 주문 API `5xx`, 원본 큐 지연, 이벤트 소스 매핑 실패, DLQ 적체를 알람으로 관측한다. Blue/Green 라우터에도 API `5xx` 알람이 있다. [Order 알람](../infra/cfn/order/order.yml) · [Blue/Green 라우터 알람](../infra/cfn/order/emoji-item-order-blue-green.yml) |
| Amazon SNS | 공통 알림 스택의 `SnsTopicArn`을 주문 스택의 `OrderOperationsTopicArn`에 전달하면 주문 알람이 같은 SNS에 발행된다. Burst의 자체 알림 토픽은 공통 ARN을 지정하지 않는 구성에서 사용한다. [공통 SNS와 Slack](../infra/cfn/platform/slack-dlq-alerts.yml) · [주문 알림 배포 설정](../scripts/burst-cost-optimizer-emoji-item/README.md) |
| Amazon Q Developer in chat applications | `AWS::Chatbot::SlackChannelConfiguration`이 SNS 경보를 지정한 Slack 채널로 전달한다. [Slack 채널 설정](../infra/cfn/platform/slack-dlq-alerts.yml) |
| AWS CloudFormation | 도메인, 공유 플랫폼, 부하 테스트 구성을 별도 스택으로 배포한다. 템플릿의 파라미터와 출력값으로 다른 스택에서 사용할 큐·테이블·함수·도메인 정보를 연결한다. 조건부 리소스의 생성 여부는 배포 파라미터에 따라 달라진다. [템플릿 모음](../infra/cfn/) · [배포 워크플로 예시](../.github/workflows/cfn-setup-order.yml) |
| AWS STS와 GitHub Actions OIDC | GitHub Actions가 OIDC로 IAM 역할을 맡아 아티팩트 업로드 또는 배포에 필요한 임시 AWS 자격증명을 받는다. 배포 역할과 아티팩트 역할의 신뢰 정책은 기존 GitHub OIDC 공급자를 참조한다. [CloudFormation 역할](../infra/cfn/gitaction/cfn.yml) · [아티팩트 역할](../infra/cfn/gitaction/artifact.yml) |

ACM 인증서, 기존 Route 53 Hosted Zone, SES 발신자 identity, 배포 아티팩트 버킷은 배포 시 외부 입력이나 사전 준비로 제공되는 구성에 해당한다. Scheduler가 실행 중에 생성하는 판매·이메일 예약도 아래 정적 리소스 집계에서 제외된다. [Cognito 배포 파라미터](../infra/cfn/user/auth.yml) · [SES 배포 전제](../notification/docs/notification-email-process.md) · [Lambda 아티팩트 설정](../infra/cfn/platform.yml)

### 공통 설정과 배포 순서

- `memeowhub-config-<환경>`은 Java 런타임, API 커스텀 도메인, CORS 허용 오리진과 Toss API 기본 URL을 `Outputs`로 제공한다. 소비 템플릿은 `Fn::GetStackOutput`으로 필요한 값을 읽는다. Config 스택과 필수 출력을 먼저 확인한 뒤 소비 스택 변경 세트를 적용한다. Config 출력만 바꾸면 기존 소비 스택이 자동 갱신되지 않으므로, 변경값을 반영할 스택도 업데이트한다. [Config 스택](../infra/cfn/config.yml) · [AWS Fn::GetStackOutput](https://docs.aws.amazon.com/AWSCloudFormation/latest/TemplateReference/intrinsic-function-reference-getstackoutput.html)
- 주문 알람 배포 권한을 처음 반영할 때는 `artifact.yml`로 `memeowhub-gitaction-artifact` 업데이트 완료 → S3 경유 `cfn.yml`로 `memeowhub-gitaction-cfn` 업데이트 완료 → 주문 스택 반영 순서로 진행한다. 첫 IAM 스택이 새 관리형 정책을 그룹에 연결할 권한을 부여하고, 두 번째 IAM 스택이 주문 알람 생성·삭제 권한을 배포 사용자에게 연결한다. [아티팩트 IAM](../infra/cfn/gitaction/artifact.yml) · [배포 IAM](../infra/cfn/gitaction/cfn.yml) · [IAM 워크플로](../.github/workflows/gitaction-iam.yml)

## 주요 요청 흐름

- **보호 API** — 브라우저의 세션 쿠키 → API Gateway → SessionAuthorizer → DynamoDB Session 조회 → 업무 Lambda. Gateway에서 인가 결과를 캐시하는 경로에서는 캐시 미스 시 세션을 조회한다. [인증 구현 노트](review-notes.md#5-cognito-로그인과-서버-세션-인가)
- **상품 승인과 판매 상태 반영** — 상품 상태와 카탈로그 Outbox 저장 → DynamoDB Streams와 SQS → 카탈로그 소비 Lambda → CommerceCatalog 업데이트. 판매 시각에 맞춘 후속 처리는 Scheduler가 연결한다. [Product](../infra/cfn/product/product.yml) · [CommerceCatalog](../infra/cfn/commercecatalog/commerce.catalog.yml)
- **폭주 주문 준비** — `POST /v2/orders/burst/prepare`의 공통 핸들러가 `targetType`을 확인한다. 두 유형이 연결된 Burst 스택에서는 상품과 이모지·밈 이모지 요청을 유형별 FIFO 큐와 소비 Lambda에 보낸다. `202`는 접수 응답이며, 상태·상세 조회에서 주문 저장 완료를 확인한다. [Burst Order 스택](../infra/cfn/order/burst-order.yml) · [주문 준비 부하 실측](../order/docs/burst-emoji-item-order-comparison.md)
- **결제 승인과 후속 처리** — 결제 Lambda가 TossPayments 승인과 주문 정보를 검증한 뒤 결제 결과·Payment Outbox를 함께 저장한다. Outbox는 Streams → 발행 Lambda → Standard SQS → 소비 Lambda로 이어진다. 결제 알림은 별도 Pipes 경로에서 처리한다. [결제 스택](../infra/cfn/payment/payment.yml) · [폭주 결제 승인](../payment/docs/burst-payment-process.md) · [결제 알림 경로](../notification/docs/payment-email-and-user-verification.md)
- **타임세일 운영 라우팅** — 공개 Order·Payment API 매핑이 타임세일 Dispatcher를 가리키도록 구성할 수 있다. Dispatcher는 행사 기간·가격·수량을 검증해 행사 주문을 Burst로 보내고, 일반 주문은 Normal로 전달한다. 원장에 기록한 경로는 행사 종료 후 기존 접수의 조회·재시도·결제에도 사용한다. 상품 결제는 Burst, 이모지 결제는 General 승인 경로를 사용한다. Scheduler와 결제 완료 Pipes가 행사 상태와 미완료 작업을 확인한다. [타임세일 운영 구성](../scripts/time-sale/README.md) · [Dispatcher 템플릿](../infra/cfn/promotion/time-sale-routing.yml)
- **dev Blue/Green 전환** — 별도 라우터가 배포 단계와 멱등성 키별 경로를 저장한다. `Promote` 후 신규 접수를 Green으로 보내고, `Rollback` 후 신규 접수를 General로 돌린다. 기존 주문은 기록된 경로를 유지한다. 타임세일 스택에 `BlueGreenOrderApiId`를 연결한 경우 행사 검증을 통과한 이모지 주문 준비를 이 라우터로 전달할 수 있다. [dev 전환 및 장애 관측](deploy-blue-green.md) · [Blue/Green 라우터 스택](../infra/cfn/order/emoji-item-order-blue-green.yml)

## 템플릿별 역할

저장소의 CloudFormation 템플릿 52개를 정리했다. 주요 논리 ID는 테이블, 스토리지, 예약, 파이프 중심으로 표시했다. 일반·폭주·비용 최적화 템플릿에 같은 ID가 반복될 수 있다.

| 템플릿 | 사용 목적 | 주요 논리 ID |
| --- | --- | --- |
| [cart/burst-cart.yml](../infra/cfn/cart/burst-cart.yml) | 폭주 환경에서도 장바구니 API와 상태 저장을 제공하는 대체 템플릿이다. | `CartsTable` |
| [cart/cart.yml](../infra/cfn/cart/cart.yml) | 회원 장바구니와 장바구니 항목의 추가·변경·삭제·조회 API를 제공하고 장바구니 상태를 저장한다. | `CartsTable` |
| [chatbot/chatbot.yml](../infra/cfn/chatbot/chatbot.yml) | 가이드용 S3 및 S3 Vectors, Bedrock Knowledge Base, 챗봇 HTTP API, 문서 동기화·인덱싱 큐와 Lambda를 연결한다. | `DocumentBucket`, `VectorBucket`, `GuideIndex`, `GuideKnowledgeBase` |
| [chatbot/commerce-catalog-kb.json](../infra/cfn/chatbot/commerce-catalog-kb.json) | 상품 검색 전용 S3 문서 버킷과 벡터 인덱스, Bedrock Knowledge Base, 수집 소스 및 서비스 역할을 만든다. | `DocumentBucket`, `VectorBucket`, `CommerceCatalogIndex`, `CommerceCatalogKnowledgeBase` |
| [comment/comment.yml](../infra/cfn/comment/comment.yml) | 게시글 댓글·답글과 상품 카탈로그 후기를 처리한다. 댓글 저장소와 조회·수정·삭제 API, 댓글 삭제에 따른 리액션 후속 처리 연결을 구성한다. | `CommentsTable` |
| [commercecatalog/burst-commerce.catalog.yml](../infra/cfn/commercecatalog/burst-commerce.catalog.yml) | 폭주 경로용 추가 카탈로그 테이블과 연결을 제공하는 대체 템플릿이다. | `CommerceCatalogTable`, `CommerceCatalogOutboxTable`, `BurstCommerceCatalogTable` |
| [commercecatalog/commerce.catalog.yml](../infra/cfn/commercecatalog/commerce.catalog.yml) | 상품·이모지·밈모지의 통합 조회 데이터를 저장하고 목록·상세·검색에 제공한다. Catalog Outbox, 변경 소비, 판매 스케줄 처리를 연결한다. | `CommerceCatalogTable`, `CommerceCatalogOutboxTable` |
| [commercecatalog/cost-optimized-commerce.catalog.yml](../infra/cfn/commercecatalog/cost-optimized-commerce.catalog.yml) | 기존 카탈로그 소유 스택을 대상으로 Catalog 테이블·인덱스를 온디맨드로 설정하는 비용 최적화 템플릿이다. | `CommerceCatalogTable`, `CommerceCatalogOutboxTable` |
| [commercemetric/commerce-metric.yml](../infra/cfn/commercemetric/commerce-metric.yml) | 카탈로그와 관련된 서비스 집계 지표를 저장할 DynamoDB 테이블을 제공한다. | `CommerceMetricTable` |
| [config.yml](../infra/cfn/config.yml) | 환경별 런타임, API 도메인, CORS와 Toss API URL을 공통 출력으로 제공한다. | `StackHandle` |
| [emoji-item-entitlement/burst-emoji-item-entitlement.yml](../infra/cfn/emoji-item-entitlement/burst-emoji-item-entitlement.yml) | 폭주 구성에서 이모지 아이템 구매 권한 저장과 조회를 제공하는 대체 템플릿이다. | `EmojiItemEntitlementTable` |
| [emoji-item-entitlement/emoji-item-entitlement.yml](../infra/cfn/emoji-item-entitlement/emoji-item-entitlement.yml) | 구매로 확보한 이모지·밈모지 이용 권한을 저장하고 로그인 사용자의 권한 현황 조회를 제공한다. | `EmojiItemEntitlementTable` |
| [emoji/emoji.yml](../infra/cfn/emoji/emoji.yml) | 이모지 팩과 이미지의 등록·검수·조회·관리 API 및 이모지 저장소를 배포한다. | `EmojiTable` |
| [file/file.yml](../infra/cfn/file/file.yml) | 파일 Presign API, 파일 메타데이터와 Outbox, 업로드 후속 처리, private·public S3 버킷, 공개 파일 CDN을 연결한다. | `PrivateBucket`, `PublicBucket`, `FilesTable`, `FileOutboxTable` |
| [gitaction/artifact.yml](../infra/cfn/gitaction/artifact.yml) | GitHub Actions가 S3 아티팩트를 올리거나 읽도록 OIDC 역할과 관련 정책을 부여한다. | `GitHubOidcArtifactRole` |
| [gitaction/cfn.yml](../infra/cfn/gitaction/cfn.yml) | GitHub Actions의 CloudFormation 배포와 리소스 관리 역할, 정책, IAM 그룹 연결을 구성한다. | `GitHubOidcCfnRole` |
| [inventory/burst-inventory.yml](../infra/cfn/inventory/burst-inventory.yml) | 기본 재고 구성에 폭주용 재고·Outbox·예약 반환 Inbox와 처리 경로를 추가한다. | `InventoryTable`, `InventoryOutboxTable`, `InventoryReservationReleaseInboxTable`, `BurstInventoryTable`, `BurstInventoryOutboxTable`, `BurstInventoryReservationReleaseInboxTable` |
| [inventory/inventory.yml](../infra/cfn/inventory/inventory.yml) | 옵션별 수량을 저장한다. Inventory Outbox와 예약 반환 Inbox를 사용해 재고 변경 이벤트와 중복 반환을 처리한다. | `InventoryTable`, `InventoryOutboxTable`, `InventoryReservationReleaseInboxTable` |
| [meme/meme.yml](../infra/cfn/meme/meme.yml) | 밈 등록·조회·관리를 지원하고 예약 Lambda가 공개용 밈 스냅샷을 작성하도록 연결한다. | `MemeTable`, `MemeSnapshotSchedule` |
| [memeemoji/memeemoji.yml](../infra/cfn/memeemoji/memeemoji.yml) | 밈모지 요청, 검수, 최종 등록, 조회를 처리하고 밈모지 데이터를 저장한다. | `MemeEmojiTable` |
| [mypage/mypage.yml](../infra/cfn/mypage/mypage.yml) | 여러 도메인의 사용자별 정보를 종합하는 API와 세션 인증, 집계 Lambda를 제공한다. | `MyPageLambdaRole`, `GetMyPageFn` |
| [notification/burst-notification-email.yml](../infra/cfn/notification/burst-notification-email.yml) | 폭주 환경에 대응하는 이메일 예약·발송·실패 큐 경로를 정의한다. | `EmailDeliveryTable`, `EmailScheduleGroup`, `EmailOutboxPipe` |
| [notification/burst-notification-payment-email.yml](../infra/cfn/notification/burst-notification-payment-email.yml) | 폭주 결제 완료 Stream을 별도 알림 처리 경로에 연결한다. | `CompletionPipe` |
| [notification/burst-notification.yml](../infra/cfn/notification/burst-notification.yml) | 폭주 경로에서 인앱 알림과 Outbox의 후속 처리를 연결하는 대체 템플릿이다. | `NotificationTable`, `NotificationOutboxTable` |
| [notification/notification-email.yml](../infra/cfn/notification/notification-email.yml) | 이메일 Outbox를 Pipes와 SQS로 전달한다. 소비 Lambda가 스케줄을 등록하고 이메일 전달 상태를 저장한다. | `EmailDeliveryTable`, `EmailScheduleGroup`, `EmailOutboxPipe` |
| [notification/notification-payment-email.yml](../infra/cfn/notification/notification-payment-email.yml) | 일반 결제 완료 Stream 이벤트를 독립 알림 소비자에게 전달해 결제·환불 알림을 생성한다. | `CompletionPipe` |
| [notification/notification.yml](../infra/cfn/notification/notification.yml) | 인앱 알림과 Outbox를 저장하고 알림 목록·읽음 처리·이벤트 소비를 제공한다. | `NotificationTable`, `NotificationOutboxTable` |
| [order/best-practice-emoji-item-order.yml](../infra/cfn/order/best-practice-emoji-item-order.yml) | 이모지 폭주 비교용 전용 접수 API, FIFO 및 DLQ, 접수·재시도 테이블과 복구 경로를 제공한다. | `EmojiItemOrderReceiptTable`, `EmojiItemOrderRetryTable` |
| [order/burst-order.yml](../infra/cfn/order/burst-order.yml) | 폭주 주문 접수와 처리 큐, 복구·캠페인 모니터링·경보, 일부 Lambda 동시성 제어를 추가한다. | `OrderRetryTable`, `OrdersTable`, `OrderOutboxTable`, `OrderPrepareQueueTable`, `BurstOrderPrepareQueueTable`, `BurstAlarmTopic`, `EmojiItemOrderQueueTable`, `EmojiItemOrderRetryTable` |
| [order/cost-optimized-emoji-item-order.yml](../infra/cfn/order/cost-optimized-emoji-item-order.yml) | 공유 주문 데이터를 사용하면서 이모지 폭주 접수·재시도 테이블과 FIFO 경로를 전용 리소스로 구성한다. | `EmojiItemOrderReceiptTable`, `EmojiItemOrderRetryTable` |
| [order/cost-optimized-order.yml](../infra/cfn/order/cost-optimized-order.yml) | 공유 Orders·Outbox를 소유하는 기존 스택의 리소스 식별자를 유지하며 용량 방식을 조정한다. | `OrdersTable`, `OrderOutboxTable`, `OrderPrepareQueueTable`, `EmojiItemOrderRetryTable` |
| [order/emoji-item-order-blue-green.yml](../infra/cfn/order/emoji-item-order-blue-green.yml) | dev 주문 준비 진입점과 경로 고정 상태를 제공한다. 상품 워크로드에서는 기존 경로에 맞는 결제 승인 라우트도 연결한다. | `RoutingState`, `Router`, `OrderRouterApiServerErrorAlarm` |
| [order/order.yml](../infra/cfn/order/order.yml) | 일반 주문 접수·준비·조회·취소 API, 주문과 Outbox 저장, FIFO 기반 비동기 접수·소비를 구성한다. | `OrdersTable`, `OrderOutboxTable`, `OrderPrepareQueueTable`, `EmojiItemOrderRetryTable` |
| [payment/burst-payment.yml](../infra/cfn/payment/burst-payment.yml) | 폭주 결제용 데이터·이벤트·재시도 경로 및 동시성 조정을 추가한다. | `PaymentRetryTable`, `PaymentsTable`, `PaymentsOutboxTable`, `BurstPaymentsTable`, `BurstPaymentsOutboxTable`, `BurstPaymentRetryTable` |
| [payment/payment.yml](../infra/cfn/payment/payment.yml) | 결제 처리 API, Payments·Outbox·재시도 상태, 결제 후속 소비 및 실패 복구 작업을 구성한다. | `PaymentRetryTable`, `PaymentsTable`, `PaymentsOutboxTable` |
| [platform.yml](../infra/cfn/platform.yml) | 환경 조건을 만족할 때 Lambda 별칭의 Provisioned Concurrency를 설정하는 운영 Lambda와 역할을 배포한다. | `PlatformOpsLambdaRole`, `PlatformProvisionedConcurrencySetterFn` |
| [platform/slack-dlq-alerts.yml](../infra/cfn/platform/slack-dlq-alerts.yml) | 선택한 큐의 DLQ 경보와 도메인 스택이 공유할 SNS·운영 Slack 연결을 제공한다. | `AdminDlqTopic`, `SlackDlqChannel` |
| [post/post.yml](../infra/cfn/post/post.yml) | 게시글의 등록·조회·수정·삭제와 게시글 저장소를 구성한다. | `PostsTable` |
| [product/burst-product.yml](../infra/cfn/product/burst-product.yml) | 폭주 경로용 상품 저장소와 연결을 추가하고 해당 환경의 상품 조회 처리량을 조정할 수 있게 한다. | `ProductsTable`, `ProductOutboxTable`, `BurstProductsTable` |
| [product/product.yml](../infra/cfn/product/product.yml) | 상품 초안·승인·조회·수정 API와 상품 및 Outbox 저장소를 배포한다. 일부 읽기 API에는 확장 정책을 연결한다. | `ProductsTable`, `ProductOutboxTable` |
| [promotion/promotion.yml](../infra/cfn/promotion/promotion.yml) | 프로모션 등록·검수·결제 관련 API, 성과·분석·Outbox 저장, 프로모션 처리·정리·타임세일 준비 작업을 구성한다. | `PromotionsTable`, `DailyPromotionPerformancesTable`, `PromotionOutboxTable`, `PromotionScheduleGroup`, `PromotionCleanupSchedule`, `PromotionDueSchedule`, `PromotionAnalysisTable` |
| [promotion/time-sale-routing.yml](../infra/cfn/promotion/time-sale-routing.yml) | 타임세일 진입점과 경로 원장, Dispatcher·Controller, 상태 재확인, 결제 완료 Pipes를 배포한다. | `RoutingState`, `ReconcileSchedule`, `NormalPaymentCompletionPipe`, `BurstPaymentCompletionPipe` |
| [public-json/public-json.yml](../infra/cfn/public-json/public-json.yml) | 공개 JSON 매니페스트와 스냅샷을 서비스할 S3 오리진 및 CloudFront를 정의한다. 버킷 생성은 조건부다. | `PublicJsonBucket` |
| [reaction/reaction.yml](../infra/cfn/reaction/reaction.yml) | 게시글·댓글·상품 후기의 이모지·밈모지 리액션 등록·취소·조회와 리액션 저장소를 구성한다. | `ReactionsTable` |
| [reservation/burst-reservation.yml](../infra/cfn/reservation/burst-reservation.yml) | 폭주 재고 점유와 Outbox 저장소, 만료 검사 경로를 추가한다. | `ReservationTable`, `ReservationOutboxTable`, `BurstReservationTable`, `BurstReservationOutboxTable` |
| [reservation/reservation.yml](../infra/cfn/reservation/reservation.yml) | 재고 예약·점유와 예약 Outbox를 저장하고 만료 예약을 검사하는 주기 작업을 연결한다. | `ReservationTable`, `ReservationOutboxTable` |
| [settlement/settlement.yml](../infra/cfn/settlement/settlement.yml) | 주문 Stream을 소비해 정산 원장을 반영하고 기존 Order API에 정산 경로를 연결한다. | `SettlementTable`, `SettlementOrdersMapping`, `SettlementDependencyLayer` |
| [session/cost-optimized-session.yml](../infra/cfn/session/cost-optimized-session.yml) | 기존 Session 스택의 리소스 식별자를 유지하면서 테이블과 인덱스의 용량 모드를 조정한다. | `SessionTable` |
| [session/session.yml](../infra/cfn/session/session.yml) | 서버 세션, 세션 ID 조회 인덱스, 만료 TTL 및 refresh token 암호화용 KMS 키를 구성한다. | `SessionTable` |
| [trade-record-archive/trade-record-archive.yml](../infra/cfn/trade-record-archive/trade-record-archive.yml) | Order·Payment·Promotion 보존 대상의 S3 복사·이관, 카탈로그와 조건부 Scheduler를 선언한다. | `TradeArchiveBucket`, `TradeArchiveCatalog`, `ArchiveSchedule` |
| [user/auth.yml](../infra/cfn/user/auth.yml) | Cognito User Pool과 Kakao OIDC, OAuth 클라이언트, 사용자 풀 트리거 및 선택적 로그인 도메인을 구성한다. | `UserPool` |
| [user/user.yml](../infra/cfn/user/user.yml) | 사용자·Outbox, 인증 API, SessionAuthorizer와 회원 탈퇴 준비·아카이브 작업을 구성한다. | `UserTable`, `UserOutboxTable`, `UserWithdrawalJobsTable`, `UserWithdrawalArchiveBucket` |

## 선언된 CloudFormation 리소스 타입

`infra/cfn`의 YAML·JSON 템플릿에서 `Resources` 아래의 직접 선언을 집계했다. **52개 템플릿, 50개 리소스 타입, 2,364개 선언**이다. 조건부·대체 템플릿을 포함하며, 프런트엔드 워크플로와 애플리케이션이 실행 중에 만드는 리소스는 집계 범위 밖이다.

| 리소스 타입 | 선언 수 | 사용 목적 |
| --- | ---: | --- |
| `AWS::ApiGatewayV2::Api` | 35 | 도메인별 HTTP 요청 진입점을 제공한다. |
| `AWS::ApiGatewayV2::ApiMapping` | 30 | 공용 API 도메인의 기본 경로를 대상 API와 Stage에 연결한다. |
| `AWS::ApiGatewayV2::Authorizer` | 34 | 보호 경로에서 쿠키 세션 검증 Lambda를 호출하는 설정이다. |
| `AWS::ApiGatewayV2::DomainName` | 4 | API용 HTTPS 커스텀 호스트를 정의한다. |
| `AWS::ApiGatewayV2::Integration` | 221 | Route 요청을 Lambda 등 처리 대상으로 전달한다. |
| `AWS::ApiGatewayV2::Route` | 288 | HTTP 메서드와 경로에 인증 설정과 처리 대상을 연결한다. |
| `AWS::ApiGatewayV2::Stage` | 35 | API 배포 단위와 자동 배포·로깅 등 Stage 설정을 관리한다. |
| `AWS::ApplicationAutoScaling::ScalableTarget` | 6 | 람다 별칭의 확장 대상과 최소·최대 용량을 등록한다. |
| `AWS::ApplicationAutoScaling::ScalingPolicy` | 6 | 확장 대상의 사전 준비 동시성을 조정할 정책을 지정한다. |
| `AWS::Bedrock::DataSource` | 2 | Knowledge Base가 수집할 S3 문서 위치와 수집 구성을 지정한다. |
| `AWS::Bedrock::KnowledgeBase` | 2 | 가이드 또는 상품 문서를 수집하고 벡터 검색을 제공한다. |
| `AWS::Chatbot::SlackChannelConfiguration` | 2 | SNS 운영 알림을 지정한 Slack 채널로 연결한다. |
| `AWS::CloudFormation::WaitConditionHandle` | 1 | 공통 Config 스택의 리소스 선언 자리로 사용한다. |
| `AWS::CloudFront::Distribution` | 2 | 공개 이미지와 JSON을 CDN으로 전달한다. |
| `AWS::CloudFront::OriginAccessControl` | 2 | CloudFront가 S3 오리진에 보낼 요청에 서명하도록 구성한다. |
| `AWS::CloudWatch::Alarm` | 95 | API 5xx, 소비 실패, 큐 지연과 DLQ 적체 등에 경보 임계값을 적용한다. |
| `AWS::Cognito::UserPool` | 1 | 로그인 계정과 소셜 인증을 관리한다. |
| `AWS::Cognito::UserPoolClient` | 1 | OAuth 클라이언트의 콜백과 허용 인증 흐름을 설정한다. |
| `AWS::Cognito::UserPoolDomain` | 1 | Cognito 로그인용 호스트를 설정한다. |
| `AWS::Cognito::UserPoolIdentityProvider` | 1 | Cognito에 Kakao OIDC를 연결한다. |
| `AWS::DynamoDB::Table` | 87 | 원본 상태, 조회용 데이터, Outbox, 접수·재시도·중복 방지 정보를 저장한다. |
| `AWS::Events::Rule` | 19 | 이벤트 조건 또는 주기에 따라 처리 대상을 호출한다. |
| `AWS::IAM::Group` | 5 | 선언한 배포 관련 IAM 사용자 권한을 그룹으로 묶는다. |
| `AWS::IAM::GroupPolicy` | 1 | IAM 그룹에 인라인 정책을 연결한다. |
| `AWS::IAM::ManagedPolicy` | 41 | 역할이나 그룹에 붙일 관리형 권한 집합을 만든다. |
| `AWS::IAM::Policy` | 17 | 템플릿에서 지정한 역할이나 그룹에 추가 권한을 부여한다. |
| `AWS::IAM::Role` | 105 | 서비스 실행 및 배포에 사용할 신뢰 관계와 권한을 정의한다. |
| `AWS::IAM::UserToGroupAddition` | 5 | 선언한 IAM 사용자를 권한 그룹에 연결한다. |
| `AWS::KMS::Alias` | 2 | 세션 refresh token 암호화 키에 별칭을 부여한다. |
| `AWS::KMS::Key` | 2 | 세션 토큰 암복호화에 사용할 고객 관리형 키를 만든다. |
| `AWS::Lambda::Alias` | 163 | 함수 버전을 API 및 운영 설정에서 사용할 이름에 연결한다. |
| `AWS::Lambda::EventInvokeConfig` | 12 | Lambda 비동기 호출의 재시도와 전달 설정을 관리한다. |
| `AWS::Lambda::EventSourceMapping` | 72 | SQS 또는 Streams 이벤트를 함수로 배치 전달한다. |
| `AWS::Lambda::Function` | 317 | HTTP·이벤트·예약 작업을 실행하는 함수를 배포한다. |
| `AWS::Lambda::LayerVersion` | 128 | 함수가 참조할 공통 실행 파일·라이브러리 레이어 버전을 게시한다. |
| `AWS::Lambda::Permission` | 282 | API Gateway나 EventBridge 같은 호출 주체가 함수를 실행하도록 권한을 부여한다. |
| `AWS::Lambda::Version` | 163 | 배포된 Lambda 코드와 구성을 버전으로 고정한다. |
| `AWS::Logs::LogGroup` | 20 | Lambda나 API 등의 로그를 묶고 보관 조건을 지정한다. |
| `AWS::Pipes::Pipe` | 6 | Stream 이벤트에 필터와 대상 큐를 지정한다. |
| `AWS::Route53::RecordSet` | 5 | API 또는 Cognito 도메인 이름을 DNS에 연결한다. |
| `AWS::S3::Bucket` | 7 | 파일·공개 JSON·Bedrock 수집 문서·아카이브 객체를 저장한다. |
| `AWS::S3::BucketPolicy` | 3 | S3 버킷의 CloudFront 접근, 워커 권한 또는 보안 조건을 구성한다. |
| `AWS::S3Vectors::Index` | 2 | 벡터와 검색 메타데이터를 조회하는 인덱스를 정의한다. |
| `AWS::S3Vectors::VectorBucket` | 2 | Bedrock Knowledge Base의 벡터 인덱스를 담는 저장소를 만든다. |
| `AWS::SNS::Topic` | 2 | CloudWatch 경보를 운영 알림 대상으로 전달한다. |
| `AWS::SNS::TopicPolicy` | 2 | CloudWatch 등 토픽 발행 주체의 권한을 지정한다. |
| `AWS::SQS::Queue` | 110 | 비동기 작업 메시지를 보관한다. 실패 이벤트 보관용 DLQ도 같은 리소스 타입이다. |
| `AWS::SQS::QueuePolicy` | 2 | 지정한 주체나 서비스에서 큐에 메시지를 보낼 수 있도록 권한을 부여한다. |

# 이모지 아이템 주문 준비 폭주 인프라 General을 처음 구성하게 된 배경

같은 이모지에 주문이 몰릴 때 주문을 빠르게 접수하고, 
실제 주문 저장은 큐에서 처리할 수 있도록 기존 Order 스택에 비동기 준비 경로를 구성했다. 
기존 세션 인증과 주문 조회 API를 재사용해 접수, 소비, 저장, 상세 조회를 한 경로에서 검증하는 기준 구성이 General이다.
주문 준비 실측의 판정 범위는 주문 행 확인까지다.

General의 접수 Lambda는 요청을 기록하고 같은 이모지의 메시지를 하나의 SQS FIFO 그룹에 넣는다. 
소비 Lambda가 주문을 저장하고, 클라이언트는 접수 상태를 조회한 뒤 주문 상세의 ID와 멱등성 키로 결과를 확인한다. 
이 구성은 이모지별로 접수 순서를 유지하며 주문을 순차 소비한다. [General CloudFormation](../../infra/cfn/order/order.yml)

### 참고사항 · 결제 부하의 PG 대역

주문 준비 실측은 주문 행 확인까지를 대상으로 한다. 
결제 실측 부하 테스트를 TossPayment 승인 API에 트래픽을 직접 보내지 않는 이유는 아래와 같다.

- **호출 제한.** 대량 요청은 외부 PG의 호출 제한을 유발할 수 있다. TossPayments는 라이브 API에 비정상적으로 많은 요청을 보내면 HTTP 429가 반환될 수 있다고 안내한다. 요청 제한이나 접속 차단이 발생하면 내부 처리 한계를 측정하기 전에 발송 조건이 깨진다. [TossPayments 코어 API](https://docs.tosspayments.com/reference)
- **서비스 정책과 공유 환경.** PG에 부하를 걸어야 한다면 허용 범위와 트래픽 상한을 제공자와 사전에 협의해야 한다. 사전 협의 없는 대량 트래픽은 계약이나 이용 정책의 허용 범위를 벗어날 수 있고, 공용 테스트 환경의 다른 이용자에게 영향을 줄 수 있다.
- **병목 분리.** 외부 네트워크 왕복 시간과 PG 응답 지연을 고정된 스텁 응답으로 대체하면 내부 승인 처리, Payment·Outbox 저장, 후속 소비에 걸린 시간을 비교할 수 있다.
- **테스트 데이터와 거래 비용.** 대량 요청은 테스트 결제 내역을 부풀리고, 설정 오류로 라이브 키를 사용하면 실제 승인·취소 및 비용 발생으로 이어질 수 있다. 결제 부하용 코드는 로컬 스텁 주소와 가짜 키만 사용한다. [TossPayments API 키와 인증](https://docs.tosspayments.com/reference/using-api/api-keys) · [인증과 멱등키](https://docs.tosspayments.com/reference/using-api/authorization)

위와 같은 이유로 별도 HTTP 스텁으로 승인 응답과 지연을 제어하는 테스트 코드로 확인한다.

- [General 부하 테스트 구성과 결과](#general-부하-테스트-구성과-결과)
- [General 인프라의 한계](#general-인프라의-한계)
- [Cost Optimizer와 Best Practice의 CloudFormation 구성](#cost-optimizer와-best-practice의-cloudformation-구성)
- [Cost Optimizer 부하 실측과 업샘플링](#cost-optimizer-부하-실측과-업샘플링)
- [Best Practice 부하 실측](#best-practice-부하-실측)
- [결제 부하 테스트 · 로컬 PG 스텁](#결제-부하-테스트--로컬-pg-스텁)
- [실측 결과 비교와 인프라 선택](#실측-결과-비교와-인프라-선택)


## General 부하 테스트 구성과 결과

<a id="general-v2-실측-표본-5회-평균"></a>

General은 기존 Order 스택의 `POST /burst/prepare`로 접수하고 준비 상태 API와 주문 상세 GET으로 저장 여부를 확인했다. 
한 라운드에서 고유 구매자로 같은 이모지에 **1건 → 10건 → 50건**을 각각 1초 동안 발송하도록 했다. 
세 부하를 모두 마친 5개 라운드, 총 15개 실행을 집계했다. 
최초 POST부터 300초 이내에 전건 유효한 HTTP 202와 주문 ID·멱등성 키 일치를 확인하면 통과로 판정했다.
[측정과 판정 기준](#측정-단계와-판정)


### 측정 단계와 판정

고유 구매자가 같은 이모지에 한 건씩 주문한다.
실행기는 응답을 기다리지 않고 목표 도착률에 따라 POST를 발송한다.
**초별 발송 목표 충족**과 **300초 내 주문 완료**를 각각 판정한다. 
완료 기준은 유효한 HTTP 202 수신과 주문 상세의 주문 ID·멱등성 키 일치다.

접수 P95는 유효한 202를 받은 요청, 주문 확인 P95는 상세 조회로 검증된 요청을 집계한다. 
전체 확인 시간은 첫 발송부터 마지막 주문 상세 검증까지이며, 큐 대기와 상태 폴링을 포함한다.
409·5xx·통신 오류로 접수 여부가 불확실하면 같은 멱등성 키로 상태를 재조회하고, 기한까지 결과가 없으면 미확인으로 따로 집계한다.
[실행 옵션과 결과 JSON](../../scripts/burst-emoji-item/README.md)

### 부하별 5회 평균

| 지표 | 1 API | 10 API | 50 API |
| --- | ---: | ---: | ---: |
| 첫 1초 발송 평균 | 1.00/1건 | 10.00/10건 | 21.60/50건 |
| 첫 1초 발송 목표 충족 | 5/5회 | 5/5회 | 0/5회 |
| HTTP 202 접수 평균 · 합계 | 1.00건 · 5/5 (100.00%) | 9.80건 · 49/50 (98.00%) | 43.40건 · 217/250 (86.80%) |
| HTTP 500 응답 평균 · 합계 | 0.00건 · 0/5 (0.00%) | 0.20건 · 1/50 (2.00%) | 6.60건 · 33/250 (13.20%) |
| 5분 내 주문 행 확인 평균 · 합계 | 1.00건 · 5/5 (100.00%) | 9.60건 · 48/50 (96.00%) | 8.00건 · 40/250 (16.00%) |
| 5분 내 미확인 평균 · 합계 | 0.00건 · 0/5 (0.00%) | 0.40건 · 2/50 (4.00%) | 42.00건 · 210/250 (84.00%) |
| 공통 5분 기준 통과 | 5/5회 | 3/5회 | 0/5회 |
| 202 접수 평균 / P50 평균 / P95 평균 (초) | 1.98 / 1.98 / 1.98 | 0.68 / 0.34 / 1.41 | 1.57 / 1.40 / 2.82 |
| 주문 확인 평균 / P50 평균 / P95 평균 (초) | 5.71 / 5.71 / 5.71 | 5.70 / 4.55 / 13.60 | 17.51 / 16.96 / 21.03 |
| 전체 주문 확인 평균 (초, 전건 확인 라운드) | 5.71 (5/5회) | 14.60 (4/5회) | — (0/5회) |

건수는 라운드별 값을 평균 냈으며, 합계 비율은 전체 발송 건수를 분모로 사용했다. 지연 평균은 각 라운드의 요청별 평균을 다시 평균 낸 값이다. P50·P95는 라운드별 분위수의 평균이다. 접수 지연은 유효한 202 응답, 주문 확인 지연은 검증에 성공한 주문만 집계한다. 전체 주문 확인 평균에는 전건이 검증된 라운드만 포함했다. 10 API 1차에서는 500 응답 1건도 주문 행이 확인됐으나 전건 202 조건을 충족하지 못했다. 세 부하에서 확정된 접수 거부와 업무 실패는 각각 0건이었다.

### 라운드별 집계

각 셀은 **첫 1초 발송 / HTTP 202 접수 / 5분 내 주문 행 확인** 건수다.

| 라운드 | 1 API | 10 API | 50 API |
| --- | ---: | ---: | ---: |
| 1차 | 1 / 1 / 1 | 10 / 9 / 10 | 22 / 39 / 9 |
| 2차 | 1 / 1 / 1 | 10 / 10 / 10 | 20 / 43 / 5 |
| 3차 | 1 / 1 / 1 | 10 / 10 / 10 | 19 / 47 / 9 |
| 4차 | 1 / 1 / 1 | 10 / 10 / 10 | 24 / 45 / 5 |
| 5차 | 1 / 1 / 1 | 10 / 10 / 8 | 23 / 43 / 12 |

### 1 API 시작 조건

| 시작 조건 | 표본 수 | 202 접수 평균 (초) | 주문 행 확인 평균 (초) |
| --- | ---: | ---: | ---: |
| 콜드 스타트 지정 (1·5차) | 2 | 3.30 | 8.02 |
| 시작 상태 미분류 (2~4차) | 3 | 1.10 | 4.16 |

1·5차 1 API는 사용자가 지정한 콜드 스타트 측정이다. 원본에 Lambda Init/Restore 로그가 없어 2~4차는 시작 상태를 미분류로 두었다. 10·50 API에는 이 분류를 적용하지 않았다.

[1차 원본](<C:/Users/user/Documents/memeowhub-order-benchmarks/general-20261111T072104Z-3bd8ac5e-v2/comparison-v2.json>) · [2차 원본](<C:/Users/user/Documents/memeowhub-order-benchmarks/general-20261111T074048Z-c9951f33-v2/comparison-v2.json>) · [3차 원본](<C:/Users/user/Documents/memeowhub-order-benchmarks/general-20261111T075047Z-f2dfe9a8-v2/comparison-v2.json>) · [4차 원본](<C:/Users/user/Documents/memeowhub-order-benchmarks/general-20261111T080100Z-d6203902-v2/comparison-v2.json>) · [5차 원본](<C:/Users/user/Documents/memeowhub-order-benchmarks/general-20261111T085336Z-93a83573-v2/comparison-v2.json>)

## General 인프라의 한계

<a id="general-인프라-한계와-cost-optimizer의-개선-범위"></a>

50건 시나리오에서 첫 1초 발송은 평균 **21.60건**이었다. 5회 합계로 HTTP 202는 **217/250건**, 300초 내 주문 확인은 **40/250건(16%)**이었다. 미확인 210건의 최종 상태는 관측 기한 안에 확정되지 않았다.

- **FIFO 그룹 병목.** 소비 매핑의 최대 동시성은 10이지만 같은 이모지의 메시지가 한 그룹에 들어간다. 1·2차 CloudWatch의 소비 Lambda 최대 동시 실행은 두 회차 모두 1이었다. 이 경로에서는 매핑 상한을 올려도 같은 그룹의 메시지가 직렬로 처리된다.
- **Orders 쓰기 스로틀.** 기본 구성은 Orders, GSI, Order Outbox에 프로비저닝 용량을 사용한다. 첫 두 회차의 실행 시작 구간에서 Orders 쓰기 스로틀이 각각 8건과 6건 관측됐다. 큐 그룹을 분리하더라도 공유 저장소 쓰기 용량을 함께 다뤄야 하는 이유다.
- **발송 목표 미달.** 50건을 첫 1초 안에 보낸 회차는 0/5였다. 관측값은 발송이 분산된 조건의 결과이므로 General의 지속 처리량을 산정하는 근거에는 한계가 있다.

![General 이모지 폭주의 FIFO 적체와 주문 쓰기 스로틀](assets/order-failures/general-burst-bottleneck.png)


## Cost Optimizer와 Best Practice의 CloudFormation 구성

두 대안은 General에서 관측한 직렬 소비와 쓰기 스로틀을 줄이기 위해 FIFO 그룹을 **구매자·이모지 조합**으로 나누고, 공유 주문 저장소를 온디맨드로 사용한다. 같은 구매자·이모지 주문의 순서는 유지된다. 두 구성 모두 전용 접수·상태 API로 부하를 받으며, 세션 인증과 주문 상세 조회는 기존 API를 사용한다.

| 계층 | Cost Optimizer | Best Practice                                                                                                                      |
| --- | --- |------------------------------------------------------------------------------------------------------------------------------------|
| 전용 주문 준비 스택 | [cost-optimized-emoji-item-order.yml](../../infra/cfn/order/cost-optimized-emoji-item-order.yml). HTTP API, FIFO·DLQ, 접수·재시도 테이블과 RetryDueIndex, Lambda 5개 | [best-practice-emoji-item-order.yml](../../infra/cfn/order/best-practice-emoji-item-order.yml). 동등한 전용 주문 준비 리소스와 공용 AWS SDK Layer |
| SQS와 소비 매핑 | 메인 FIFO 최대 동시성 **32** / 배치 **10**. 업무 재시도 6회, SQS 최대 수신 12회, 발행 복구 1분 주기, DLQ 대조 최대 동시성 2 / 배치 1 | Cost Optimizer 인프라와 같은 구성 값                                                                                                        |
| 주문·카탈로그·세션 저장소 | [Order](../../infra/cfn/order/cost-optimized-order.yml)·[Catalog](../../infra/cfn/commercecatalog/cost-optimized-commerce.catalog.yml)·[Session](../../infra/cfn/session/cost-optimized-session.yml)의 전용 템플릿으로 공유 테이블과 대상 GSI를 온디맨드로 전환 | 배포 과정에서 공유 Orders·Order Outbox·Catalog·Session의 온디맨드 상태를 확인하고 필요한 전환을 적용                                                           |
| Lambda 메모리 | 접수·상태·큐 소비·발행 복구·DLQ 대조 모두 **1,536 MB** | 접수·큐 소비·발행 복구·DLQ 대조 **2,048 MB**, 상태 조회 **1,536 MB**                                                                              |
| Lambda 배포 | 기존 fat JAR 경로와 선택형 Layer | 접수·소비 ZIP 2개와 공용 SDK Layer 1개. Lambda 5개가 같은 Layer 버전을 참조                                                                          |
| 공유 결제·소유권 | 주문 준비 배포는 Order·Catalog·Session·인증에 집중 | 기존 결제 핸들러를 재사용하고 Payments·Payment Outbox·Payment Retry와 이모지 소유권을 온디맨드 전환 대상으로 추가. Payment Outbox 스트림 배치와 대상 소비자 동시성은 기본 최소 10 목표   |

두 구성의 전용 Lambda는 Java 17·ARM64·30초·SnapStart를 기본으로 사용한다. 위 표는 배포 정의 기준이며, 실측 회차의 함수 버전과 실제 메모리 설정은 실행에 연결된 설정을 기준으로 해석한다. [Cost Optimizer 배포](../../scripts/burst-cost-optimizer-emoji-item/README.md) · [Best Practice 배포](../../scripts/burst-best-practice-emoji-item/README.md)

### 운영 장단점

| 기준 | Cost Optimizer | Best Practice |
| --- | --- | --- |
| 배포와 운영 | **장점** 주문 준비 중심이라 공유 스택 변경 범위와 배포 산출물 관리가 상대적으로 단순하다. **부담** 기본 템플릿은 접수·조회·소비에 같은 메모리 파라미터를 사용한다. | **장점** 상태 조회와 처리 함수의 메모리를 분리하고, 공용 SDK Layer를 한 버전으로 관리한다. **부담** 함수 ZIP과 Layer의 버전 호환 및 롤백, 공유 결제·소유권 변경까지 함께 확인해야 한다. |
| 예상 비용 | **장점** 청구 실행 시간이 같으면 처리 함수의 낮은 메모리로 Lambda 실행비가 적다. | **부담** 처리 함수의 기본 메모리 증가로 실행비가 높아질 수 있다. **상쇄 조건** 메모리가 바뀐 함수의 청구 실행 시간이 25% 줄면 해당 실행비는 같다. |
| 결제 후속 처리 | **장점** 기존 Payment 스택과 배치·동시성 설정을 재사용해 공유 결제 서비스 변경이 적다. **부담** 기존 소비 상한과 저장 용량에서 부하가 커지면 후속 처리 적체가 늘 수 있다. | **장점** Payment Outbox 스트림 배치와 대상 SQS 소비 동시성을 늘리고 결제·소유권 저장소를 온디맨드로 전환할 수 있다. **부담** 데이터 쓰기가 더 동시에 집중될 수 있어 큐 적체·스로틀을 확인하고, 공유 결제 스택 변경과 복원을 관리해야 한다. |


### 월별 예상 비용

Cost Optimizer 부하 측정 당시에는 **Order Retry와 Payment Retry DynamoDB 테이블을 운영하지 않았다**. 두 재시도 테이블이 후속 인프라 작업에서 반영된 점을 감안해, 측정 당시 구성을 비용 기준선으로 두고, 두 구성 모두 같은 사용량의 온디맨드 Retry 테이블을 운영하는 경우를 계산했다. AWS 서울(`ap-northeast-2`), 30일, USD 기준이며 두 구성의 주문량과 주문 준비 Lambda 청구 실행 시간은 동일하게 가정했다.

| 월 주문 준비 건수 | Cost Optimizer · 실측 당시 구성 | Cost Optimizer · Retry 2개 운영 | Best Practice · Retry 2개 운영 | 동일 조건의 Cost Optimizer 절감액 (절감률) |
| ---: | ---: | ---: | ---: | ---: |
| 10만 | $2.18 | $3.35 | $3.58 | $0.23 (6.4%) |
| 100만 | $20.90 | $32.19 | $34.22 | $2.03 (5.9%) |
| 1,000만 | $208.13 | $320.62 | $340.65 | $20.03 (5.9%) |

절감액과 비율은 두 Retry 테이블을 운영하는 동일 조건에서 반올림 전 비용으로 계산했다. 월 주문량과 결제 시도율은 산정 가정이다.

| 월 100만 건 산정 항목 | 사용량 가정과 적용 단가 | Cost Optimizer · 실측 당시 | Cost Optimizer · Retry 2개 운영 | Best Practice · Retry 2개 운영 |
| --- | --- | ---: | ---: | ---: |
| API Gateway HTTP API | 주문당 접수·상태·상세 조회 각 1회, 100만 요청당 $1.23 | $3.69 | $3.69 | $3.69 |
| SQS FIFO | 주문당 발행 1회, 수신·삭제는 평균 5건씩 배치해 합계 1.4회. 100만 요청당 $0.50 | $0.70 | $0.70 | $0.70 |
| DynamoDB Standard 온디맨드 | 아래 Retry 테이블을 제외한 주문당 12 WRU와 6 RRU. 100만 WRU당 $0.68, 100만 RRU당 $0.1355 | $8.97 | $8.97 | $8.97 |
| DynamoDB Order Retry · RetryDueIndex 포함 | 주문당 15 WRU·2 RRU, 월평균 저장 1 GB, 복구 폴링 읽기 | $0.00 | $10.77 | $10.77 |
| DynamoDB Payment Retry · RetryDueIndex 포함 | 주문의 10%가 결제 시도, 시도당 7 WRU·1 RRU, 월평균 저장 0.05 GB, 복구 폴링 읽기 | $0.00 | $0.53 | $0.53 |
| 전용 Lambda 호출 | 주문당 접수 1회, 상태 조회 1회, 큐 소비 0.2회. 발행 복구 43,200회/월 추가. 100만 호출당 $0.20 | $0.45 | $0.45 | $0.45 |
| 전용 Lambda 실행 | 청구 시간은 접수 200ms, 상태 조회 50ms, 5건 소비 배치 500ms, 발행 복구 100ms 가정. ARM 1GB·초당 $0.0000133334 | $7.09 | $7.09 | $9.12 |
| **주요 서비스 소계** | **무료 사용량·할인·세금 적용 전** | **$20.90** | **$32.19** | **$34.22** |

월 100만 건에서 Retry 테이블 두 개를 추가하면 Cost Optimizer 소계가 **$11.29** 늘어난다. 합계는 반올림 전 금액으로 계산했다. Retry 테이블은 온디맨드 요청 단가와 저장 단가 $0.27075/GB·월을 적용했다. 1 KB 이하 항목과 인덱스 갱신을 가정한 정상 처리의 예시다. Order Retry는 주문 발행·준비 기록, Payment Retry는 PG 승인 재시도 기록을 계산에 포함했다. 복구 폴링은 각 테이블에서 1분마다 8개 샤드에 빈 조회를 하며 조회당 0.5 RRU가 드는 경우를 기준으로 월 172,800 RRU씩 반영했다. Payment Retry는 PG 승인 경로의 폴링만 계산했다. PAYMENT_OUTBOX 복구 폴링과 실제 재시도로 늘어난 요청은 별도다. [AWS DynamoDB 과금 기준](https://aws.amazon.com/dynamodb/pricing/) · [서울 리전 DynamoDB 단가](https://dynobase.dev/dynamodb-pricing-calculator/)

현재 Cost Optimizer 템플릿의 전용 Order Retry를 같은 가정으로 반영하면 월 100만 건의 **Cost Optimizer 주문 준비 비용은 $31.66**이다. 공유 Payment Retry는 기존 Payment 스택의 자원이며 이 주문 준비 비용에서 별도다. Best Practice는 공유 Payment Retry를 온디맨드 전환 대상으로 포함한다. [Cost Optimizer 주문 준비 템플릿](../../infra/cfn/order/cost-optimized-emoji-item-order.yml) · [공유 Payment 템플릿](../../infra/cfn/payment/payment.yml)

CloudWatch 로그·알람, Retry 외 DynamoDB 저장·백업과 Retry PITR, S3 아티팩트, 데이터 전송, 빈 큐 폴링·DLQ, 공유 인증·주문 상세 Lambda, Payment Retry 외 결제·소유권 비용은 이 소계에서 제외했다. 주문 확인 시간에는 상태 조회 대기가 포함되어 Lambda 청구 실행 시간에는 함수별 가정값을 사용했다. 이 구성의 Java 관리형 런타임에서 SnapStart 자체에 대한 별도 요금은 없다. [서울 Lambda 단가](https://cloudcostdb.com/aws/compute/lambda/) · [AWS Lambda 과금 기준](https://aws.amazon.com/lambda/pricing/) · [서울 HTTP API 단가](https://cloudcostdb.com/aws/networking/api-gateway/) · [서울 SQS 단가](https://cloudcostdb.com/aws/integration/sqs/)

메모리가 바뀐 함수만 보면 실행 시간이 같을 때 1,536 MB의 Lambda 실행 요금은 2,048 MB보다 **25% 낮다**. Best Practice에서 이 함수들의 합산 청구 실행 시간이 **25% 줄면** 해당 실행 요금은 같다. 상태 조회는 양쪽 모두 1,536 MB다. 실제 절감률은 함수별 `Billed Duration`, 요청 수, SQS 배치 크기, DynamoDB 사용량을 같은 부하에서 수집해야 확정할 수 있다.

## Cost Optimizer 부하 실측과 업샘플링

<a id="비용-절감형-dev-실측-결과"></a>

1·10·50·100건은 1초, 200건은 100 RPS로 2초 동안 발송했다. 각 조건을 두 번 실행했고, 전 회차에서 목표 시간 내 발송과 300초 내 전건 주문 확인을 충족했다. [1차 실행 원본](<C:/Users/user/Documents/memeowhub-order-benchmarks/cost-optimizer-20261111T104723Z-4d9209ea-v2/comparison-v2.json>) · [2차 실행 원본](<C:/Users/user/Documents/memeowhub-order-benchmarks/cost-optimizer-20261111T105557Z-82f76bbe-v2/comparison-v2.json>)

| 주문 수 | 실제 초별 발송 · 회차당 | 발송 목표 충족 | HTTP 202 · 두 회차 합계 | 300초 내 주문 확인 · 두 회차 합계 |
| ---: | --- | ---: | ---: | ---: |
| 1 | 1 | 2/2 | 2/2 | 2/2 |
| 10 | 10 | 2/2 | 20/20 | 20/20 |
| 50 | 50 | 2/2 | 100/100 | 100/100 |
| 100 | 100 | 2/2 | 200/200 | 200/200 |
| 200 | 100 → 100 | 2/2 | 400/400 | 400/400 |

아래 보간값은 각 실측 회차의 지연 요약값 사이에서 계산했다. 5개 값의 평균은 실측 2개의 평균과 같다. 발송 판정, 접수·주문 확인 건수, 후속 인프라 선택은 실측 원본을 기준으로 한다.


### Cost Optimizer 지연 표본 1~5

Cost Optimizer 실행 원본 두 라운드에서 1·10·50·100·200건의 지연 지표를 가져왔다. 이 기록은 **실측 10개와 선형 보간 15개, 총 25개**를 보존한다. 정확한 밀리초 값과 실측 원본 경로는 JSON에 기록했다. [업샘플링 기록 JSON](burst-emoji-item-order-optimizer-five-sample-comparison-v2.json)

| 표본 | 부하별 개수 | 총개수 | 산출 근거 |
| --- | ---: | ---: | --- |
| 1·2 | 2 | 10 | 1차·2차 실행 원본 |
| 3·4·5 | 3 | 15 | 각 지연 지표를 `1차 값 + (2차 값 - 1차 값) × 비율`로 계산. 비율은 차례대로 25%·50%·75% |

아래 각 셀은 **접수 P95 / 주문 확인 P95 / 전체 주문 확인 시간**이며, 단위는 초다. 원본의 밀리초 값으로 계산한 뒤 소수점 둘째 자리까지 표시했다.

| 주문 수 · 발송 구간 | 표본 1 · 실측 | 표본 2 · 실측 | 표본 3 · 25% 보간 | 표본 4 · 50% 보간 | 표본 5 · 75% 보간 |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1건 · 1초 | 5.56 / 12.85 / 12.85 | 0.36 / 5.94 / 5.94 | 4.26 / 11.12 / 11.12 | 2.96 / 9.39 / 9.40 | 1.66 / 7.67 / 7.67 |
| 10건 · 1초 | 3.60 / 5.13 / 5.96 | 0.26 / 2.32 / 3.17 | 2.77 / 4.43 / 5.26 | 1.93 / 3.72 / 4.57 | 1.10 / 3.02 / 3.87 |
| 50건 · 1초 | 1.87 / 10.90 / 12.03 | 0.24 / 9.21 / 10.34 | 1.46 / 10.48 / 11.60 | 1.05 / 10.06 / 11.18 | 0.64 / 9.63 / 10.76 |
| 100건 · 1초 | 1.88 / 18.19 / 19.53 | 0.29 / 18.08 / 19.48 | 1.48 / 18.16 / 19.52 | 1.08 / 18.14 / 19.50 | 0.68 / 18.11 / 19.49 |
| 200건 · 2초 | 0.24 / 32.05 / 34.83 | 0.23 / 33.20 / 35.93 | 0.24 / 32.34 / 35.10 | 0.24 / 32.62 / 35.38 | 0.23 / 32.91 / 35.65 |

기존 500건·5초 표는 1·2차 실행 원본에 해당 부하가 없어 이번 보간 범위에서 제외했다. 기존 문서의 500건 참고값은 같은 지표 순서로 0.24 / 67.96 / 73.71, 0.24 / 74.14 / 80.41, 0.24 / 81.55 / 88.45, 0.24 / 90.61 / 98.28, 0.24 / 101.94 / 110.56이다.

## Best Practice 부하 실측

1·10·50·100·200건을 각 1회 실행했다. 1,000건은 목표 100 RPS와 200 RPS에서 각 5회 실행했다. 두 발송률 모두 표본 3에만 사전 웜업 요청 1건을 보냈다. 상태·상세 조회는 합산 초당 최대 20회이며 판정 기한은 최초 POST부터 300초다. [1~200건 실측 집계 JSON](burst-emoji-item-order-best-practice-dev-20261207.json)

| 주문 수 · 목표 | 실측 회차 | 발송 목표 충족 | HTTP 202 및 300초 내 주문 상세 확인 | 전건 상세 확인 시간 |
| --- | ---: | ---: | ---: | ---: |
| 1건 · 1 RPS | 1 | 1/1 | 1/1 | 6.59초 |
| 10건 · 10 RPS | 1 | 1/1 | 10/10 | 3.78초 |
| 50건 · 50 RPS | 1 | 1/1 | 50/50 | 11.88초 |
| 100건 · 100 RPS × 1초 | 1 | 0/1 | 100/100 | 17.89초 |
| 200건 · 100 RPS × 2초 | 1 | 0/1 | 200/200 | 34.13초 |
| 1,000건 · 100 RPS × 10초 | 5 | 0/5 | 5,000/5,000 | 177.44~206.49초 |
| 1,000건 · 200 RPS × 5초 | 5 | 0/5 | 5,000/5,000 | 167.97~175.38초 |

1,000건의 **전건 주문 저장 확인**은 마지막 준비 상태 `SUCCEEDED`와 주문 ID를 받기까지의 시간으로, 100 RPS 목표에서 평균 **97.87초**, 200 RPS 목표에서 **89.53초**였다. 표의 **전건 상세 확인** 시간은 이후 주문 GET으로 ID와 멱등성 키까지 검증한 시점이다.


<details>

<summary>부하별 상세 수치와 실행 원본</summary>

AWS `memeowhub-order-best-practice-dev`로 주문을 접수하고 `memeowhub-order-dev`에서 주문 상세를 조회했다. 1~200건은 이모지-5 (`00af7b6c-aa54-4637-8fd4-f5c36c3ad9bc`)로 부하별 1회 실행했다. 1,000건은 목표 100 RPS와 200 RPS를 각각 5회 실행했다. 각 발송률의 표본 1·2·4·5는 사전 웜업 없이, 표본 3은 웜업 요청 1건 후 측정했다. 단가는 모두 10원이다. 주문 상태와 상세 조회는 합산 초당 최대 20회, 판정 기한은 최초 POST부터 300초였다. [1~200건 실측 집계 JSON](burst-emoji-item-order-best-practice-dev-20261207.json)

| 요청 | 목표 발송 | 실제 초별 발송 | HTTP 202 | 300초 내 주문 상세 확인 | 발송 목표 |
| --- | --- | --- | ---: | ---: | --- |
| 1건 | 1 RPS × 1초 | 1 | 1/1 | 1/1 | 충족 |
| 10건 | 10 RPS × 1초 | 10 | 10/10 | 10/10 | 충족 |
| 50건 | 50 RPS × 1초 | 50 | 50/50 | 50/50 | 충족 |
| 100건 | 100 RPS × 1초 | 99 → 1 | 100/100 | 100/100 | 미달 |
| 200건 | 100 RPS × 2초 | 99 → 100 → 1 | 200/200 | 200/200 | 미달 |
| 1,000건 · 표본 1 | 100 RPS × 10초 | 99 → 100 → 100 → 100 → 100 → 101 → 99 → 100 → 100 → 100 → 1 | 1,000/1,000 | 1,000/1,000 | 미달 |
| 1,000건 · 표본 2 | 100 RPS × 10초 | 99 → 100 → 99 → 101 → 100 → 100 → 100 → 100 → 100 → 100 → 1 | 1,000/1,000 | 1,000/1,000 | 미달 |
| 1,000건 · 표본 3 | 100 RPS × 10초 | 99 → 100 → 100 → 100 → 100 → 100 → 100 → 100 → 100 → 99 → 2 | 1,000/1,000 | 1,000/1,000 | 미달 |
| 1,000건 · 표본 4 | 100 RPS × 10초 | 99 → 100 → 100 → 101 → 99 → 100 → 99 → 100 → 94 → 77 → 31 | 1,000/1,000 | 1,000/1,000 | 미달 |
| 1,000건 · 표본 5 | 100 RPS × 10초 | 94 → 91 → 114 → 98 → 102 → 100 → 100 → 100 → 100 → 100 → 1 | 1,000/1,000 | 1,000/1,000 | 미달 |
| 1,000건 · 표본 1 | 200 RPS × 5초 | 175 → 222 → 199 → 201 → 200 → 3 | 1,000/1,000 | 1,000/1,000 | 미달 |
| 1,000건 · 표본 2 | 200 RPS × 5초 | 197 → 200 → 200 → 200 → 200 → 3 | 1,000/1,000 | 1,000/1,000 | 미달 |
| 1,000건 · 표본 3 | 200 RPS × 5초 | 197 → 199 → 201 → 200 → 200 → 3 | 1,000/1,000 | 1,000/1,000 | 미달 |
| 1,000건 · 표본 4 | 200 RPS × 5초 | 197 → 200 → 200 → 200 → 200 → 3 | 1,000/1,000 | 1,000/1,000 | 미달 |
| 1,000건 · 표본 5 | 200 RPS × 5초 | 175 → 222 → 200 → 200 → 200 → 3 | 1,000/1,000 | 1,000/1,000 | 미달 |

| 요청 | 접수 P95 (ms) | 접수 → 큐 성공 확인 P95 (ms) | 최초 POST → 전건 주문 저장 확인 (ms) | 접수 → 주문 상세 확인 P95 (ms) | 전건 상세 확인 (ms) |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1건 | 2,515 | 1,641 | — | 4,078 | 6,593 |
| 10건 | 1,313 | 2,625 | — | 3,344 | 3,782 |
| 50건 | 1,531 | 5,719 | — | 10,219 | 11,875 |
| 100건 | 297 | 8,360 | — | 16,391 | 17,891 |
| 200건 | 250 | 14,812 | — | 31,312 | 34,125 |
| 1,000건 · 100 RPS 목표 · 표본 1 | 2,828 | 93,843 | 108,906 | 192,156 | 206,485 |
| 1,000건 · 100 RPS 목표 · 표본 2 | 2,313 | 83,359 | 98,828 | 171,953 | 185,469 |
| 1,000건 · 100 RPS 목표 · 표본 3 | 1,250 | 81,766 | 95,734 | 168,266 | 183,125 |
| 1,000건 · 100 RPS 목표 · 표본 4 | 422 | 80,297 | 95,250 | 163,047 | 177,437 |
| 1,000건 · 100 RPS 목표 · 표본 5 | 187 | 77,000 | 90,609 | 164,625 | 178,015 |
| 1,000건 · 200 RPS 목표 · 표본 1 | 281 | 80,016 | 88,750 | 159,282 | 167,969 |
| 1,000건 · 200 RPS 목표 · 표본 2 | 188 | 80,250 | 89,250 | 163,640 | 172,422 |
| 1,000건 · 200 RPS 목표 · 표본 3 | 297 | 81,016 | 89,796 | 165,812 | 174,796 |
| 1,000건 · 200 RPS 목표 · 표본 4 | 250 | 81,187 | 90,078 | 164,640 | 173,484 |
| 1,000건 · 200 RPS 목표 · 표본 5 | 1,203 | 80,969 | 89,781 | 166,516 | 175,375 |

1~200건 회차의 고유 구매자 361명이 각각 한 번 요청했다. 표의 본 측정에서 전건 유효한 HTTP 202를 받았고 주문 ID와 멱등성 키를 대조했다. 접수 거부, 업무 실패, 미확인은 각각 0건이었다. 100건, 200건, 그리고 1,000건 열 회차는 초별 발송 판정이 미달했으며 모두 300초 내 주문 상세 확인 조건을 충족했다.

전건 주문 저장 확인 시간은 첫 POST부터 마지막 `SUCCEEDED` 상태와 주문 ID를 받은 시점까지다. 주문 처리기는 `memeowhub-orders-dev`에 주문을 저장한 뒤 `SUCCEEDED`를 기록한다. 1,000건의 모든 표본에서 마지막으로 성공 상태가 확인된 대상은 1,000번째 구매자였다. 이 열은 상태 조회 지연을 포함한 저장 완료의 상한이며 실제 DynamoDB 기록 시각은 수집하지 않았다. 두 발송률의 5회 평균은 각각 100 RPS에서 97.865초, 200 RPS에서 89.531초였다.

전건 상세 확인 시간은 실행기 발송 시작부터 별도 주문 상세 조회로 전건을 검증할 때까지다. 1~200건의 회차별 상세 JSON은 실행 폴더 `best-practice-20261206T155805Z-aa3d63c4-v2`에 있다.

### Best Practice 1,000 API (100 RPS) 표본 1

이모지-6 (`719608d0-efff-42d1-a738-885ec2c06307`, 단가 10원)을 대상으로 고유 구매자 1,000명이 1회씩 주문 준비를 요청했다. 목표는 100 RPS로 10초간 발송하는 것이었다. Best Practice dev에서 `POST /burst/emoji-items/prepare`로 접수하고 General Order dev에서 상세를 조회했다. 상태와 상세 조회는 합산 초당 최대 20회로 제한했다.

| 항목 | 실측 결과 |
| --- | ---: |
| 발송 · HTTP 202 접수 | 1,000건 · 1,000건 (100%) |
| 300초 이내 주문 상세 검증 | 1,000/1,000건 (100%) |
| 접수 거부 · 업무 실패 · 미확인 | 0건 · 0건 · 0건 |
| 실행기 발송 시작 기준 전건 상세 확인 | 206.485초 |

| 관측 구간 | 평균 (초) | P50 (초) | P95 (초) |
| --- | ---: | ---: | ---: |
| 요청 발송 → HTTP 202 접수 | 0.747 | 0.172 | 2.828 |
| HTTP 202 접수 → 큐 성공 상태 확인 | 54.809 | 55.688 | 93.843 |
| HTTP 202 접수 → 주문 상세 확인 | 153.329 | 153.329 | 192.156 |

실제 발송은 0~9초 구간에 `99 → 100 → 100 → 100 → 100 → 101 → 99 → 100 → 100 → 100`건이었고, 마지막 1건은 시작 후 10.000초에 기록됐다. 각 초에 정확히 100건을 요구하는 발송 판정은 미달해 실행기가 종료 코드 `1`을 기록했다. 주문 상세 검증은 전건 300초 기한을 충족했다.

지연은 클라이언트 관측값이며, 큐 성공과 주문 상세 확인에는 폴링 대기 시간이 포함된다. 이번 측정 범위는 주문 준비와 상세 확인까지다. 저장된 CloudWatch 지표와 FIFO 매핑 스냅샷이 없어 소비자 처리율과 병목 원인은 판정할 수 없다.

원본은 `Documents/memeowhub-order-benchmarks/best-practice-20261207T063402Z-10ea2ef5-v2`의 `comparison-v2.json`(집계)과 `best-practice-1000-sample-01-v2.json`(요청별 기록)에 있다.

### Best Practice 1,000 API (200 RPS) 표본 1

`dlahwl-7` (`17adc85c-2bd6-4f8c-8aa4-e1294fbdcd83`, 단가 10원)을 대상으로 1,000건을 발송했다. 목표는 200 RPS로 5초간 발송하는 것이었다. 전건 HTTP 202로 접수됐고 발송 시작 기준 167.969초에 주문 상세 검증을 완료했다. 5초 구간에 997건을 보냈고 마지막 3건은 5.000초에 기록됐다. 초별 발송 판정이 미달해 종료 코드 `1`이 기록됐다.

| 관측 구간 | 평균 (초) | P50 (초) | P95 (초) |
| --- | ---: | ---: | ---: |
| 요청 발송 → HTTP 202 접수 | 0.192 | 0.187 | 0.281 |
| HTTP 202 접수 → 큐 성공 상태 확인 | 45.211 | 45.235 | 80.016 |
| HTTP 202 접수 → 주문 상세 확인 | 126.362 | 127.235 | 159.282 |

원본은 `Documents/memeowhub-order-benchmarks/best-practice-20261207T064049Z-df1179fc-v2`의 `comparison-v2.json`과 `best-practice-1000-sample-01-v2.json`에 있다.

### Best Practice 1,000 API 표본 2

100 RPS 회차는 이모지-8 (`5ed4f57f-9c59-4af2-8057-108205901666`), 200 RPS 회차는 이모지-9 (`b37ccf11-5e02-47ce-8b2b-a775808609eb`)로 시작했다. 두 회차 모두 1,000건을 접수하고 300초 안에 전건 상세 확인을 마쳤다. 발송 구간 안에 각각 999건과 997건을 보냈으며 초별 발송 판정이 미달해 두 회차 모두 종료 코드 `1`을 기록했다.

| 최초 POST 기준 완료 시점 | 100 RPS 표본 2 | 200 RPS 표본 2 |
| --- | ---: | ---: |
| 마지막 HTTP 202 수신 | 10.141초 | 5.156초 |
| 마지막 주문 상세 확인 | 185.453초 | 172.422초 |

100 RPS 표본 2에서는 시작 후 첫 3초에 보낸 298건 중 216건이 접수에 1초 이상 걸렸다. 3초 이후 발송 건의 접수 P95는 188ms였다. 200 RPS 표본 2의 최장 접수 지연은 329ms였다. 표본 1에서도 100 RPS 회차 초반에 접수 지연이 집중됐다.

CloudWatch에서 100 RPS 표본 2의 접수 Lambda 평균 실행 시간은 첫 1분 구간 1,000.142ms(164회), 다음 1분 구간 132.919ms(836회)였다. 200 RPS 표본 2는 해당 1분 구간 76.779ms(1,000회)였다. 같은 구간의 API Gateway 통합 지연 P95는 각각 1,373.461ms, 107.188ms, 105.335ms로, Best Practice API 전체의 1분 집계다. 상품과 시작 시각이 회차마다 달라 발송률 자체가 접수 지연 차이를 만들었는지는 확인할 수 없다.

원본은 `Documents/memeowhub-order-benchmarks` 아래 100 RPS의 `best-practice-20261207T065454Z-8766166a-v2`와 200 RPS의 `best-practice-20261207T065825Z-c87ffef5-v2`에 있다. 각 폴더에 `comparison-v2.json`과 `best-practice-1000-sample-01-v2.json`이 있다. 실행기가 폴더마다 내부 표본 번호를 1부터 시작하므로, 문서에서는 각 발송률의 두 번째 독립 실행을 표본 2로 표시했다.

### Best Practice 1,000 API 표본 3 웜업 실측

100 RPS 표본 1과 2는 사전 웜업 없이 실행했다. 접수 P95는 각각 2.828초와 2.313초였고, 두 회차 모두 시작 후 첫 3초에 접수 지연이 집중됐다. 콜드 스타트의 영향을 받았을 가능성이 있으며, 요청별 초기화 로그가 없어 그 기여분은 확인하지 못했다.

표본 3은 첫 요청의 콜드 스타트 영향을 줄이기 위해, 본 측정 직전에 mock 세션으로 접수 Lambda에 수량 `0`인 주문을 한 건 보냈다. 두 회차 모두 예상된 HTTP `400 VALID-ERROR`를 받았다. 이 응답은 주문 큐에 저장하기 전의 검증에서 발생하며, 본 측정 1,000건의 지연과 성공률 집계에는 포함하지 않았다. [표본 3 PowerShell 실행 스크립트](../../scripts/burst-best-practice-emoji-item/run-1000-with-warmup.ps1)

| 지표 | 100 RPS 표본 3 | 200 RPS 표본 3 |
| --- | ---: | ---: |
| 상품 | 이모지-10 | 이모지-11 |
| 웜업 HTTP 400 응답 시간 | 1.656초 | 0.360초 |
| 목표 시간 안에 발송 | 998/1,000건 | 997/1,000건 |
| 접수 P5 / P50 / P95 | 125 / 156 / 1,250ms | 125 / 156 / 297ms |
| 접수에 1초 이상 걸린 건수 | 123건 | 5건 |
| 최초 POST부터 마지막 HTTP 202 수신 | 10.172초 | 5.140초 |
| 최초 POST부터 전건 상세 확인 | 183.125초 | 174.796초 |

두 회차 모두 1,000건을 접수하고 300초 내에 전건 상세를 확인했다. 마지막 각각 2건과 3건이 시작 후 10.000초와 5.000초에 기록돼 초별 발송 판정은 미달했고 종료 코드는 `1`이었다. 100 RPS의 접수 P95는 표본 2의 2.313초에서 1.250초로 낮아졌고, 200 RPS는 188ms에서 297ms로 높아졌다. 상품과 실행 시각이 달라 이 차이만으로 웜업 효과를 확정할 수 없다.

CloudWatch에서 해당 1분 구간의 접수 Lambda 평균 실행 시간은 143.993ms(1,001회)였다. 200 RPS 회차는 첫 1분 구간 79.702ms(833회), 다음 1분 구간 66.794ms(168회)였다. 같은 구간의 API Gateway 통합 지연 P95는 각각 1,027.102ms, 129.335ms, 81.584ms였다. Lambda 실행 건수에는 웜업 1건이 포함되며, API Gateway 지표는 상태 조회를 포함하는 API 전체의 1분 집계다.

원본은 `Documents/memeowhub-order-benchmarks` 아래 100 RPS의 `best-practice-20261207T072510Z-971e32f9-v2`와 200 RPS의 `best-practice-20261207T073346Z-c3829934-v2`에 있다. 각 폴더에 `comparison-v2.json`과 `best-practice-1000-sample-01-v2.json`이 있다.

### Best Practice 1,000 API 표본 4 무웜업 실측

이모지-12와 이모지-13을 사전 웜업 없이 각각 1,000건씩 발송했다. 두 회차 모두 전건 HTTP 202를 받았고 300초 내 상세 검증을 마쳤다. 실행기의 초별 발송 판정은 두 회차 모두 미달해 종료 코드 `1`을 기록했다.

| 지표 | 이모지-12 · 200 RPS | 이모지-13 · 100 RPS |
| --- | ---: | ---: |
| 목표 발송 구간 내 요청 수 | 997/1,000건 | 969/1,000건 |
| 첫 요청의 접수 시간 | 328ms | 297ms |
| 접수 P5 / P50 / P95 | 125 / 156 / 250ms | 125 / 156 / 422ms |
| 접수에 1초 이상 걸린 건수 | 26건 | 0건 |
| 최초 POST부터 마지막 HTTP 202 수신 | 5.140초 | 10.453초 |
| 최초 POST부터 전건 상세 확인 | 173.484초 | 177.422초 |

200 RPS에서는 1초 이상 걸린 26건 중 25건이 첫 1초에 발송됐다. 100 RPS에서는 접수 지연 최댓값이 984ms였고, 31건이 목표 발송 창을 넘겼다. 원본에 Lambda 초기화·복원 로그가 없어 첫 요청에서 콜드 스타트가 발생했는지는 확인하지 못했다.

원본은 `Documents/memeowhub-order-benchmarks` 아래 200 RPS의 `best-practice-20261207T074042Z-10011297-v2`와 100 RPS의 `best-practice-20261207T074401Z-039763bf-v2`에 있다. 각 폴더에 `comparison-v2.json`과 `best-practice-1000-sample-01-v2.json`이 있다.

### Best Practice 1,000 API 표본 5 무웜업 실측

두 회차 모두 사전 웜업 없이 실행했다. 1,000건 전부 HTTP 202를 받았고 300초 내 상세 검증을 마쳤다. 초별 발송 판정은 두 회차 모두 미달했으며 종료 코드는 `1`이었다.

| 지표 | 이모지-14 · 200 RPS | 이모지-15 · 100 RPS |
| --- | ---: | ---: |
| 목표 발송 구간 내 요청 수 | 997/1,000건 | 999/1,000건 |
| 첫 요청의 접수 시간 | 547ms | 312ms |
| 접수 P5 / P50 / P95 | 125 / 156 / 1,203ms | 125 / 141 / 187ms |
| 접수에 1초 이상 걸린 건수 | 173건 | 0건 |
| 최초 POST부터 마지막 HTTP 202 수신 | 5.141초 | 10.140초 |
| 최초 POST부터 마지막 주문 `SUCCEEDED` 확인 | 89.781초 | 90.609초 |
| 최초 POST부터 전건 상세 확인 | 175.375초 | 178.015초 |

표본 4와 비교하면 마지막 `SUCCEEDED`는 200 RPS에서 0.297초, 100 RPS에서 4.641초 더 일찍 관측됐다. 상세 확인은 각각 1.891초와 0.593초 더 늦었다. 두 회차 모두 상태·상세 조회를 합산 2,000회 수행했으며, 각 완료 시각에는 폴링 대기가 포함된다. 원본에 요청별 초기화·복원 로그가 없어 콜드 스타트 여부는 확인하지 못했다.

원본은 `Documents/memeowhub-order-benchmarks` 아래 200 RPS의 `best-practice-20261207T075242Z-6a485d9b-v2`와 100 RPS의 `best-practice-20261207T075624Z-3a8cc459-v2`에 있다. 각 폴더에 `comparison-v2.json`과 `best-practice-1000-sample-01-v2.json`이 있다.

</details>

## 결제 부하 테스트 · 로컬 PG 스텁

General, Cost Optimizer, Best Practice의 **Payment Outbox 설정을 재현한 로컬 실측**이다. 회차마다 준비된 이모지 주문 50건의 승인 핸들러를 동시에 호출하고, 세 구성에서 각각 5회 반복했다. 측정 전 구성마다 1건으로 예열했고, 회차마다 구성의 실행 순서를 바꿨다. PG HTTP 스텁은 승인에 30ms의 고정 대기를 적용한다. 승인 후 실제 Payment 저장 어댑터와 Stream·SQS 소비 핸들러를 거쳐 결제 `SUCCEEDED`, Outbox `DONE`, 주문 확정 호출과 이모지 소유권 부여 호출을 확인했다.

| 로컬 구성 | Payment Outbox 스트림 배치 | SQS 소비 동시성 상한 | SQS 배치 |
| --- | ---: | ---: | ---: |
| General | 1 | 2 | 10 |
| Cost Optimizer | 1 | 2 | 10 |
| Best Practice | 10 | 10 | 10 |

General과 Cost Optimizer는 공유 Payment 스택의 같은 기본값을 사용한다. Best Practice 배포 경로는 공유 Payment의 스트림 배치와 대상 소비 상한을 기본 10까지 높인다. 회차에서는 승인 응답을 모두 받은 뒤 Outbox Stream을 발행하고, SQS 배치를 설정된 상한으로 병렬 소비했다. [Payment CloudFormation](../../infra/cfn/payment/payment.yml) · [Best Practice 배포](../../scripts/burst-best-practice-emoji-item/README.md)

**측정 범위.** PG만 로컬 HTTP 서버로 연결했고, DynamoDB·SQS SDK와 주문·소유권 저장 경계는 대역으로 실행했다. AWS API Gateway·Lambda·DynamoDB의 네트워크와 실제 저장 용량, Lambda 시작 지연 및 결제 재시도의 성능은 측정 범위 밖이다. dev에서는 General과 공유 Payment만 확인됐으며 공유 결제 함수는 실제 TossPayments 주소를 사용 중이다. AWS에서 구성별 결제 부하를 비교하려면 공유 결제 경로와 분리된 스텁 연결 및 테스트용 저장소가 필요하다.


| 로컬 구성 | 회차 | 승인 | 후속 처리 | 승인 P95 (ms) | 전건 승인 (ms) | 전건 후속 완료 (ms) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| General | 1 | 50/50 | 50/50 | 129.9 | 132.3 | 240.4 |
| General | 2 | 50/50 | 50/50 | 119.3 | 151.0 | 188.0 |
| General | 3 | 50/50 | 50/50 | 97.8 | 101.3 | 130.1 |
| General | 4 | 50/50 | 50/50 | 85.5 | 89.4 | 129.6 |
| General | 5 | 50/50 | 50/50 | 95.8 | 100.0 | 120.3 |
| Cost Optimizer | 1 | 50/50 | 50/50 | 96.0 | 98.8 | 164.3 |
| Cost Optimizer | 2 | 50/50 | 50/50 | 118.8 | 136.6 | 178.9 |
| Cost Optimizer | 3 | 50/50 | 50/50 | 80.6 | 83.5 | 111.0 |
| Cost Optimizer | 4 | 50/50 | 50/50 | 97.2 | 99.8 | 129.5 |
| Cost Optimizer | 5 | 50/50 | 50/50 | 94.4 | 97.1 | 142.7 |
| Best Practice | 1 | 50/50 | 50/50 | 139.6 | 142.0 | 183.8 |
| Best Practice | 2 | 50/50 | 50/50 | 196.7 | 199.0 | 297.0 |
| Best Practice | 3 | 50/50 | 50/50 | 117.5 | 120.6 | 151.8 |
| Best Practice | 4 | 50/50 | 50/50 | 79.8 | 83.6 | 108.6 |
| Best Practice | 5 | 50/50 | 50/50 | 116.8 | 127.7 | 159.2 |

세 구성 모두 각 회차에서 50/50건을 승인하고 50/50건의 후속 처리를 끝냈다. General과 Cost Optimizer의 결제 설정이 같으므로 두 구성 사이의 로컬 지연 차이는 배포 설정의 성능 차이로 해석할 수 없다. Best Practice의 배치·동시성 변경에 따른 AWS 처리량과 비용은 별도 환경에서 확인해야 한다. [측정 원본 JSON](emoji-payment-load-local-v1.json) · [테스트 코드](../../payment/adapters/lambda-burst-confirm/src/test/java/com/memecommerce/payment/adapters/lambda/burst/confirm/EmojiPaymentLoadTest.java)

```powershell
.\gradlew.bat :payment:adapters:lambda-burst-confirm:test --tests '*EmojiPaymentLoadTest' --offline
```


## 실측 결과 비교와 인프라 선택

| 부하 조건 | Cost Optimizer | Best Practice |
| --- | --- | --- |
| 1·10·50건 | 각 2회. 모두 목표 안에 발송했고 300초 내 전건 확인 | 각 1회. 모두 목표 안에 발송했고 300초 내 전건 확인 |
| 100건 · 100 RPS 목표 | 발송 목표 2/2회 충족. 전건 상세 확인 평균 **19.50초** | 발송 목표 0/1회 충족. 전건 상세 확인 **17.89초** |
| 200건 · 100 RPS × 2초 목표 | 발송 목표 2/2회 충족. 전건 상세 확인 평균 **35.38초** | 발송 목표 0/1회 충족. 전건 상세 확인 **34.13초** |
| 1,000건 · 100·200 RPS 목표 | 비교 대상 실측 없음 | 각 목표로 5회 실행해 모두 300초 내 전건 상세 확인. 전건 주문 저장 확인 평균 **97.87초 / 89.53초**. 발송 목표 충족은 각각 0/5회 |

**동시 이용자가 적고 단시간 피크가 검증한 규모 안에 들어오면 Cost Optimizer가 적절하다.** 배포 산출물이 단순하고 공유 결제·소유권 설정을 재사용해 변경 범위가 작다. 사용자 수 자체보다 피크 주문률과 버스트 지속 시간을 판단 기준으로 삼는다. 현재 비교에서 양쪽이 공통으로 측정한 200건까지는 모두 300초 완료 기준을 충족했다. Cost Optimizer는 100 RPS × 2초 발송 목표를 두 번 충족했다. 월 100만 건 예시에서 두 Retry 테이블을 동일하게 운영하면 Cost Optimizer는 **$32.19**, Best Practice는 **$34.22**로, Cost Optimizer가 월 **$2.03(5.9%)** 낮다. 두 테이블이 없던 실측 당시 Cost Optimizer 구성의 추정 소계는 **$20.90**이다. [월별 예상 비용](#월별-예상-비용)

**1,000건 규모의 주문 준비나 결제·소유권까지 함께 운영해야 한다면 Best Practice를 우선 검증할 근거가 있다.** 1,000건에서 전건을 확인한 반복 기록이 있고 공유 결제 저장소의 용량 변경까지 배포에 포함한다. 다만 목표 발송 구간을 초과했고 Cost Optimizer의 같은 조건 실측이 없어, 긴 버스트에서 어느 구성이 더 빠른지는 판단할 수 없다. 100·200건에서도 Best Practice의 상세 확인 시간이 짧게 관측됐으나 실제 발송 분포와 반복 수가 다르다.

채택 범위를 1,000건으로 넓히기 전에는 동일한 주문 시나리오·웜업·조회 한도에서 두 구성을 각 5회 실행한다. 발송 목표 및 300초 완료율과 함께 큐 적체, Orders 쓰기 스로틀, 주문당 Lambda 청구 실행 시간과 비용을 비교하면 운영 여유와 가격 차이를 같은 기준으로 판단할 수 있다.

실행 참고 자료는 [공통 부하 실행기](../../scripts/burst-emoji-item/README.md), [Best Practice 배포·복구 절차](../../scripts/burst-best-practice-emoji-item/README.md), [기존 실측 집계 JSON](burst-emoji-item-order-optimizer-comparison-v1.json), [이전 합성 표본 JSON](burst-emoji-item-order-ten-sample-comparison-v1.json), [제외한 과거 관측](burst-emoji-item-order-discarded-comparison.md)에서 확인할 수 있다.

[burst-emoji-item-order-comparison.md](https://github.com/user-attachments/files/36536035/burst-emoji-item-order-comparison.md)

[Uploading deploy-blue-green.md…]()

| `AWS::Scheduler::Schedule` | 10 | 일회성 또는 반복 작업의 실행 시각과 대상을 지정한다. |
| `AWS::Scheduler::ScheduleGroup` | 3 | 관련 예약을 한 관리 범위에 묶는다. |
