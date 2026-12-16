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
| `AWS::Scheduler::Schedule` | 10 | 일회성 또는 반복 작업의 실행 시각과 대상을 지정한다. |
| `AWS::Scheduler::ScheduleGroup` | 3 | 관련 예약을 한 관리 범위에 묶는다. |
