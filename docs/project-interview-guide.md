# MeMeowHub 프로젝트 면접 가이드

참조 리비전 · 프론트엔드 `a07cfb7` · 백엔드 `da9d41a96` 및 두 저장소의 로컬 변경 포함

MeMeowHub는 실물 상품과 이모지 아이템을 탐색·구매하고, 맞춤 밈모지 제작을 의뢰하며, 게시글과 리액션으로 콘텐츠를 공유하는 커머스 플랫폼이다. 판매자와 관리자는 상품·프로모션과 심사 상태를 관리한다. 아래의 인프라 구성은 저장소의 배포 정의를 기준으로 한다. 실측과 장애 기록은 해당 실험·검증 범위와 함께 표기했다.

**60초 소개**

> MeMeowHub는 실물 상품과 디지털 이모지, 맞춤 밈모지 제작을 한곳에서 다루는 커머스 플랫폼입니다. 프론트는 React·TypeScript SPA이고, 백엔드는 Java 17·Gradle 멀티 모듈을 Lambda로 배포하는 서버리스 구조입니다. 주문에서는 접수, 준비, PG 승인, 후속 완료를 분리하고 멱등성 키와 DynamoDB 조건부 트랜잭션으로 중복 처리를 제어합니다. 검색에서는 정확한 이름을 찾는 경우와 용도에 맞춰 추천받는 경우를 구분하고 최신 카탈로그의 공개 상태를 다시 확인합니다.

## 기대효과

### 구매자·제작 의뢰자

- **밈과 이모지를 결합한 맞춤 밈모지를 의뢰할 수 있다.** 원하는 밈과 이모지를 조합해 일러스트레이터에게 제작을 요청하고, 결과물의 최종안을 확인할 수 있다. 기존 상품에서 원하는 표현을 찾기 어려운 이용자에게 직접 제작을 의뢰할 선택지를 제공한다. [밈모지 의뢰 화면](../../multi-module-project-front/prod-frontend/src/features/memeemojis/pages/MemeEmojiCreatePage.tsx) · [밈모지 최종안 승인 서비스](../meme-emoji/app/meme-emoji-app/src/main/java/com/memecommerce/memeemoji/app/ApproveMemeEmojiApplicationServiceImplV1.java)
- **첫 방문자는 AI 고객센터에서 다음 행동을 안내받을 수 있다.** ‘밈모지 제작’, ‘타임세일’, ‘결제’처럼 하려는 일을 키워드로 물으면 공개 이용 안내 문서를 바탕으로 관련 기능과 메뉴 경로를 안내한다. 상품 탐색 질문은 별도 추천 화면으로 유도하고, 추천 결과에서는 상품 상세로 이동할 수 있다. [고객센터 안내 범위](../../multi-module-project-front/prod-frontend/src/features/customer-support/constants/chatbotGuidelines.ts) · [추천 결과 상세 링크](../../multi-module-project-front/prod-frontend/src/features/customer-support/components/ChatbotAnswer.tsx)
- **향후 확장 · 디지털 상품 구매 포인트.** 마일리지처럼 쓸 수 있는 포인트를 구매하고 이모지·밈모지 결제에 적용한다면, 소액 결제 부담을 줄이고 재구매를 유도할 수 있다. 포인트 판매·차감은 향후 확장안이며, 할인 효과는 포인트 가격과 적용 정책에 따른다. [MVP 범위](product/mvp_1/mvp-roadmap-1.1.md#1차-mvp에서-다루지-않는-범위)

### 판매자·제작자·관리자

- **제작 적합성과 의뢰자의 결과물 확인을 단계별 조건으로 관리한다.** 밈모지 초안에서 관리자와 일러스트레이터의 승인 상태를 각각 기록하고, 최종안은 의뢰자 확인을 거친 상태에서 관리자 승인이 가능하다. 검토 순서와 이전 상태를 백엔드가 검사해, 일부 승인이나 잘못된 순서로 다음 단계가 열릴 위험을 줄였다. [밈모지 승인 서비스](../meme-emoji/app/meme-emoji-app/src/main/java/com/memecommerce/memeemoji/app/ApproveMemeEmojiApplicationServiceImplV1.java)
- **판매자의 홍보 수단과 관리자의 노출 통제를 함께 제공한다.** 판매자는 배너·검색 부스트·타임세일 중 목적에 맞는 방식을 선택할 수 있다. 검색 부스트는 조건과 공개 정책을 통과한 후보에 적용하며, 카탈로그가 관리자 차단 상태를 소유해 원본 상품 이벤트가 재전달돼도 차단 결정이 덮이는 위험을 줄였다. [프로모션 상세 화면](../../multi-module-project-front/prod-frontend/src/features/promotions/pages/PromotionDetailPage.tsx) · [카탈로그 검색 설계](../commerce-catalog/docs/catalog-vector-search-design.md) · [검색 노출 정책의 변경 책임](#36-카탈로그-검색-노출의-소유권)

### 서비스 운영·개발

- **주문이 몰릴 때 접수와 주문 생성의 처리량을 따로 관리한다.** 이모지 주문을 FIFO 큐로 접수하고 구매자·이모지 단위 그룹을 적용한 구성으로, 동일 이모지에 몰린 서로 다른 구매자의 요청을 병렬로 소비할 수 있다. 같은 멱등 키로 들어오는 재시도는 기존 접수로 연결하고, 적용된 쓰기 경로는 조건부 트랜잭션과 Outbox로 중복 처리와 부분 실패를 제어한다. 부하 검증에서도 HTTP 202 접수와 실제 주문 생성 확인을 별도로 집계했다. [이모지 주문 부하 관측](../order/docs/burst-emoji-item-order-comparison.md) · [주문·결제 회귀 검증](../payment/docs/burst-order-payment-local-tests.md)
- **이모지 주문의 Blue–Green 전환 중에도 기존 접수의 처리 경로를 유지한다.** 테스트용 전환 경로에서 신규 접수만 General에서 Best Practice로 넘기고, 기존 요청의 조회와 재시도는 처음 접수된 환경으로 보낸다. 롤백 때도 신규 접수만 Blue로 복귀시키고 Green에 남은 요청은 처리와 대조를 마칠 수 있도록 드레이닝 절차를 뒀다. [Blue–Green 전환 구조](#general에서-best-practice로-전환하는-이모지-주문-인프라) · [라우터 구현](../infra/runtime/emoji-order-blue-green/router.py)
- **단일 책임 원칙(SRP)을 적용해 모놀리스보다 변경 범위를 좁혔다.** BackOffice는 Spring Boot 단일 앱으로 배포했다. MeMeowHub는 Gradle 멀티모듈로 Order·Payment·Catalog 등의 책임을 나누고, API Gateway가 도메인 경로를 연결하며 Lambda는 주문 접수·상태 조회·이벤트 소비처럼 유스케이스별로 나눈다. 주문 접수 방식이 바뀔 때 조회·소비 경로까지 같은 단위로 수정하거나 배포해야 하는 범위를 줄일 수 있다. 공통 스택·계약에 영향을 주는 변경은 관련 도메인과 함께 검증한다. [백엔드 모듈 구조](#백엔드-기술) · [Order API와 Lambda 배포 정의](../infra/cfn/order/order.yml)

## 1. AWS 인프라스트럭처

![MeMeowHub 전체 시스템 아키텍처. 웹과 API 진입, 인증, 도메인과 데이터, 파일, 주문·결제와 이벤트 처리, 타임세일, 검색과 고객센터, 배포·모니터링, Blue–Green 검증 경로를 포함합니다.](assets/memeowhub-system-architecture-full.png)

| 구간 | 배포 정의와 면접 포인트 |
| --- | --- |
| 웹과 정적 자산 | Vite의 `dist`를 S3 키 접두사 `prod/`에 배치하고 CloudFront Origin Path `/prod`로 연결한다. 뷰어의 `/index.html`은 S3의 `prod/index.html`로 전달된다. 해시 자산은 장기 캐시하고 `index.html`은 `no-store` 및 캐시 무효화를 적용한다. HTTPS 커스텀 도메인은 ACM·Route 53 설정으로 연결한다. |
| API와 인증 | HTTP API v2의 API Mapping이 도메인 Lambda로 연결된다. Cognito가 로그인과 사용자 풀 트리거를 담당하고, 보호 라우트는 Lambda Authorizer에서 세션을 검증한다. 도메인 핸들러와 서비스가 관리자 역할과 리소스 소유권을 판단한다. |
| 데이터의 동기·비동기 흐름 | 동기 조회에는 기본 키 또는 조회 패턴에 맞춘 DynamoDB 인덱스를 사용한다. 상태 변경의 업무 조건은 조건부 쓰기와 `TransactWriteItems`로 검증한다. 비동기 후속 처리 사례는 [Outbox·Streams·SQS 흐름 상세](../payment/docs/burst-order-payment-local-tests.md)에서 확인할 수 있다. |
| 파일과 운영 | File Lambda가 Presigned URL을 발급하고 브라우저가 S3에 직접 PUT한다. 객체 확인과 후속 등록은 작업 유형에 따라 진행한다. 템플릿에는 파일·공개 JSON 전달용 CloudFront 구성, SES 이메일 전송 연계, CloudWatch·SNS 기반 DLQ Slack 알림 구성이 있다. |
| 타임세일과 부하 비교 | 운영 제어 템플릿의 Python Dispatcher/Controller가 행사 상태와 기존 접수 원장에 따라 Normal·Burst 경로를 선택한다. Scheduler와 Pipes는 행사 상태와 결제 진행을 확인한다. General, Cost Optimizer, Best Practice와 이모지 주문 Blue/Green 라우터는 별도의 구성과 검증 범위를 가진다. |
| 검색과 상담 | 카탈로그 `SearchNameIndex` GSI는 정규화한 상품명 키로 정확 일치 후보를 찾는다. 유사 이름은 Bedrock·S3 Vectors 후보와 문자 2·3-gram 자카드 검증을 사용하고, 상품 추천은 의미 기반 후보를 검색한다. 검색·추천 모두 최신 카탈로그 상태를 재검증한다. 고객센터는 안내 문서 검색과 응답 생성을 사용하고, 상품 요청은 문구 규칙으로 구분한다. |

### 배포 방식과 정적 사이트 접근

백엔드 도메인 스택은 **CloudFormation 콘솔에서 도메인별 `*.yml` 템플릿을 직접 업로드**해 배포한다. 여러 도메인을 반복 배포하면 GitHub Actions 사용량 한도에 영향을 줄 수 있어 수동 배포를 병행한다. 저장소에는 GitHub Actions와 PowerShell 배포 경로도 정의되어 있다. 프론트 워크플로를 실행하는 경우 OIDC로 IAM Role을 맡아 Vite 빌드를 S3에 올리고 CloudFront를 갱신한다. 직접 CloudFormation 배포의 변경 단위는 스택이고, Vite 산출물은 별도의 정적 파일 배포 단위다. [프론트 배포 워크플로](../../multi-module-project-front/.github/workflows/deploy-prod-frontend.yml) · [백엔드 주문 스택](../infra/cfn/order/order.yml) · [로컬 주문 배포](../scripts/deploy-order.ps1)

**OAC의 적용 범위**는 CloudFront가 S3 REST origin에 보내는 요청이다. 워크플로는 SigV4 서명으로 요청을 보내고, S3 정책은 CloudFront 서비스에 해당 배포의 ARN(`AWS:SourceArn`) 조건으로 `s3:GetObject`를 허용하며 퍼블릭 액세스를 차단한다. 이 정책의 객체 범위는 버킷의 `/*`이고, S3에서 `prod/` 키를 고르는 설정은 Origin Path다. 브라우저 사용자 권한은 별도의 앱 인증과 API 권한 검사가 담당한다. [AWS OAC와 S3 정책](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/private-content-restricting-access-to-s3.html)

**SPA 직접 진입**은 운영 프론트 CloudFront 배포의 Custom Error Responses에서 S3 origin의 403·404를 모두 `/index.html`과 HTTP 200에 매핑한다. React Router는 원래 URL을 해석하고, 권한 가드의 `/403`은 금지 화면을, 미등록 경로의 `*`는 404 화면을 렌더링한다. 따라서 SPA 404 화면의 HTTP 문서 응답은 200일 수 있다. 이 설정은 배포 단위라 해당 배포의 누락된 JS·이미지에도 HTML이 반환될 수 있다. 별도 API 도메인의 403·404는 각 API의 응답 계약을 따른다. 워크플로는 기본 캐시 동작이 사용하는 origin에 `/prod`를 설정하고, 에러 캐시 최소 TTL을 0으로 둔다. 매핑 변경 시에는 기존 세부 URL 캐시까지 무효화한다. [CloudFront 사용자 지정 오류 응답](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/DownloadDistValuesErrorPages.html) · [오류 캐시 만료](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/custom-error-pages-expiration.html) · [React 라우트](../../multi-module-project-front/prod-frontend/src/App.tsx)

### DynamoDB 조회와 쓰기 정합성

- **동기 조회**는 요청에 필요한 항목을 기본 키 또는 인덱스로 읽는다. 예를 들어 상품 ID 상세는 식별자 조회이고, 상품명 정확 검색은 정규화한 이름 키를 `SearchNameIndex`에서 찾는다. 유사 검색 경로는 Bedrock 후보 검색과 문자열 검증을 사용한다. GSI는 최종 일관성을 따르므로 쓰기 직후 최신 값이 아직 보이지 않을 수 있다. [카탈로그 검색 설계](../commerce-catalog/docs/catalog-vector-search-design.md) · [DynamoDB 읽기 일관성](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/HowItWorks.ReadConsistency.html)
- **여러 항목의 원자적 쓰기**에는 `TransactWriteItems`를 사용한다. Burst 상품 주문 준비에서는 주문·예약·재고 예약·Outbox 기록을 함께 반영한다. 하나의 작업이나 조건 검사라도 실패하면 해당 트랜잭션의 변경 전체가 취소된다. [주문·결제 검증 기록](../payment/docs/burst-order-payment-local-tests.md) · [DynamoDB 트랜잭션](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/transaction-apis.html)
- **같은 항목에 대한 동시 갱신**은 적용된 경로에서 `ver`를 낙관적 락의 버전으로 사용해 제어한다. 결제 Outbox의 처리권 획득은 예상 상태와 `ver`가 모두 일치할 때만 성공하고, 같은 쓰기에서 상태를 바꾸고 `ver`를 올린다. 먼저 반영된 변경 이후 오래된 버전으로 쓰려는 작업은 조건에 실패한다. [결제 Outbox 조건부 갱신](../payment/infra/payment-infra/src/main/java/com/memecommerce/payment/infra/repository/PaymentOutboxDdbAdapterV1.java)

> 함께 성공해야 하는 DynamoDB 쓰기는 `TransactWriteItems`로 묶었습니다. 동시 실행이 같은 레코드를 덮어쓸 수 있는 경로에는 예상 버전 `ver`를 쓰기 조건에 포함했습니다. 화면이 GSI를 읽는 경우에는 인덱스 반영 시차를 별도로 고려했습니다.

### 마이페이지의 동기 조회와 비동기 갱신

`GET /v1/my-page`는 요청 한 건에서 아래 일곱 도메인의 조회 포트를 순차 호출하고, 결과를 한 응답으로 조합한다. [마이페이지 조회 구현](../my-page/app/my-page-app/src/main/java/com/memecommerce/mypage/app/MyPageApplicationServiceImplV1.java)

| 도메인 | 마이페이지 요청 중 동기 조회 | 비동기 갱신과의 관계 |
| --- | --- | --- |
| User | 프로필과 현재 사용자 역할 | 응답은 User 조회 결과를 사용한다. API 인가에 쓰는 세션 역할은 별도 스냅샷이다. |
| Cart | 내 장바구니 요약 레코드의 건수 | 결제 이벤트 처리는 주문 라인에 연결된 장바구니 항목을 결제 확정 상태로 갱신한다. 이 상태 변경과 화면의 요약 건수 조회는 별개다. |
| Product | 내 상품 요약 레코드의 건수 | 예를 들어 파일 업로드 워커가 상품 초안을 생성하는 작업은 마이페이지 요청과 독립적으로 진행한다. 화면 건수 반영은 생성과 집계 조건에 따른다. |
| Promotion | 프로모션 요약 레코드의 건수를 기본 키로 강한 읽기 | 프로모션 등록은 본체와 요약을 같은 트랜잭션에서 갱신한다. 파일 워커의 최종 이미지 반영은 별도의 비동기 작업이다. |
| Emoji | 소유자 GSI에서 삭제되지 않은 이모지 건수 | 파일 워커가 이모지 팩 초안을 만드는 경로가 있고, 건수는 도메인 저장과 GSI 반영 뒤 조회에 나타날 수 있다. |
| MemeEmoji | 소유자 GSI에서 삭제되지 않은 밈 이모지 건수 | 파일 워커에서 진행하는 최종본 제출은 기존 항목에 대한 후속 처리다. 제출 완료 자체가 건수 증가를 뜻하지 않는다. |
| Order | 상태별 요약은 기본 키로 강한 읽기, 최근 주문 최대 6건은 GSI 조회 | 결제 완료 이벤트를 주문 소비자가 적용하고, 이후 조회에서 반영된 주문 데이터를 읽는다. |

조회가 순차적이어서 도메인별 응답 시간이 누적될 수 있고, 여러 도메인을 하나의 시점으로 묶어 읽는 계약은 없다. V2에서 Personalize를 도입하면 이벤트로 개인화 DB를 갱신하고 마이페이지는 그 DB를 동기 조회하는 구조를 검토한다. 예상 효과는 요청당 조회 수 감소이고, 비용은 반영 지연·재처리·정합성 검증이다. [파일 이벤트 소비](../file/app/file-event-app/src/main/java/com/memecommerce/file/app/event/FileEventApplicationServiceImplV1.java) · [결제 이벤트 소비](../payment/app/payment-event-app/src/main/java/com/memecommerce/payment/app/event/PaymentEventApplicationServiceImplV1.java) · [주문 이벤트 소비 서비스](../order/app/order-consumer-event-app/src/main/java/com/memecommerce/order/app/consumer/event/OrderConsumerEventServiceImplV1.java) · [V2 Personalize 설계](#v2-personalize-모듈과-개인화-조회-db)

#### BackOffice와 MeMeowHub의 로그인 및 개인정보 보호 비교

![이전 프로젝트 인증 방식. BackOffice의 Spring Security 로그인과 JWT 쿠키 발급, 보호 API의 JWT·Redis 확인, 갱신과 로그아웃 흐름.](assets/backoffice-previous-authentication.png)

BackOffice는 사내 근태·회원 관리용 Spring Boot 모놀리스에서 직원 계정을 직접 인증했다. MeMeowHub는 Kakao 로그인을 Cognito User Pool과 OAuth 2.0 Authorization Code 흐름으로 연동하고, 콜백에서 앱 사용자에 연결해 웹 세션을 만든다. 두 프로젝트를 비교할 때는 **아이디·연락처 같은 개인정보, 비밀번호·토큰·세션 ID 같은 인증 비밀정보, 역할·소유권 같은 인가 정보**를 나누어 보면 보호 범위가 분명해진다. [BackOffice 포트폴리오와 복기 자료](previous-projects-interview-review.md#backoffice) · [MeMeowHub Cognito 설정](../infra/cfn/user/auth.yml)

| 비교 항목 | BackOffice | MeMeowHub |
| --- | --- | --- |
| 아이디·비밀번호의 처리 | Spring 앱이 직원 아이디와 비밀번호를 직접 받는다. 가입 시 BCrypt로 비밀번호를 **단방향 해시**해 회원 DB에 저장하고, 로그인에서 Spring Security가 입력값을 검증한다. | Kakao 로그인 흐름에서 비밀번호를 Kakao가 처리하므로 앱 백엔드는 Kakao 비밀번호를 수신하거나 저장하지 않는다. 콜백은 Cognito에서 얻은 `sub`로 앱 계정을 연결한다. |
| 연락처·프로필 등 개인정보 | 회원 DB에 아이디·이메일 등 업무에 필요한 직원 정보를 저장한다. 프론트의 localStorage에는 로그인 표시 상태와 이름·부서 등의 프로필 정보도 남긴다. | User DynamoDB에도 이메일·전화번호·주소 등 프로필 정보를 저장한다. 세션 토큰용 KMS 암호화의 적용 범위는 refresh token이다. 연락처·배송 정보의 수집 범위, 조회 권한과 보존 정책은 각 업무 흐름의 보호 대상이다. |
| 로그인 처리 위치 | `JwtAuthenticationFilter`가 `POST /api/v1/login`을 받고 `AuthenticationManager`에 검증을 위임한다. 인증이 성공하면 Spring 앱이 access JWT와 refresh JWT를 발급한다. | Cognito Hosted UI와 Kakao OIDC가 로그인을 처리한다. Callback Lambda는 authorization code를 Cognito 토큰으로 교환하고 서버 세션을 발급한다. |
| 브라우저 쿠키 | `accessToken`과 `refreshToken`을 쿠키로 보낸다. 운영 분기에는 `Secure`·`HttpOnly`·`SameSite=Strict`가 설정되어 있다. | 브라우저에는 API 호스트에 한정된 `__Host-sessionId` 쿠키로 세션 ID를 보낸다. `Secure`·`HttpOnly`·`SameSite=Lax`가 설정되어 있다. |
| 토큰과 세션 저장 | 서버는 refresh token을 Redis에 문자열로 저장하고 TTL을 설정한다. 확인한 저장 코드에는 애플리케이션 계층의 토큰 암호화가 없다. | DynamoDB 세션에 세션 ID의 **해시**와 Cognito refresh token의 **KMS 암호문**을 저장한다. 갱신·폐기에서 원문 토큰이 필요해 복호화 가능한 암호화를 사용한다. Session 스택은 대칭 KMS 키의 자동 회전을 설정한다. |
| 보호 API의 인증과 업무 인가 | `JwtAuthorizationFilter`가 액세스 JWT를 검증한다. 유효한 JWT에도 Redis의 refresh token 키 존재 여부를 확인한 뒤 Spring Security Context를 설정한다. 앱의 권한 정책은 직원·관리자 등의 역할을 사용한다. | API Gateway의 Lambda Authorizer가 캐시 미스에서 세션 ID로 DynamoDB를 조회하고 유효기간을 검사한다. `sub`·`role`을 업무 Lambda에 전달하면 업무 코드는 관리자 권한과 주문 소유권 등을 확인한다. |
| 갱신과 로그아웃 | 토큰 갱신은 앱이 담당한다. 로그아웃 핸들러는 Redis 키를 삭제하고 access·refresh 쿠키를 만료시킨다. | 갱신은 KMS에서 복호화한 refresh token으로 Cognito를 호출하고 같은 세션 ID에 최신 역할을 다시 저장한다. 로그아웃은 Cognito 토큰 폐기 성공 후 세션을 삭제하고 쿠키를 만료시킨다. User API의 Authorizer 캐시와 세션 GSI 반영 시차는 폐기나 역할 변경 반영에 영향을 줄 수 있다. |
| 호출 비용과 장애 영향 | 로그인 시 회원 DB를 조회하고, 보호 요청도 사용자 정보와 Redis 상태를 참조한다. Spring 앱이 비밀번호 검증과 토큰 수명을 운영한다. | 로그인·갱신·로그아웃에는 Cognito 호출이 추가되고, 세션 저장과 토큰 처리에는 DynamoDB·KMS 호출이 들어간다. 일반 보호 요청에서는 캐시 미스 시 세션을 조회하며 그 경로에는 Cognito 호출이나 KMS 복호화가 없다. |
| 로그에 남는 데이터 | 포트폴리오는 감사 로그와 WAF를 다룬다. 확인한 로그인 필터에는 토큰 쿠키 값을 기록하는 로그도 있어, 도입 배경을 설명할 때 비밀정보의 로그 제거까지 함께 짚을 수 있다. | 확인한 세션 Authorizer 로그는 요청 ID와 조회 시간을 기록한다. 토큰 저장 암호화와 별개로 인증 코드·토큰·쿠키가 오류 로그나 요청 캡처에 남지 않도록 관리해야 한다. |

[BackOffice 비밀번호 저장](../../BackOffice/src/main/java/com/example/backoffice/domain/member/service/MembersServiceImplV1.java) · [BackOffice 로그인 필터](../../BackOffice/src/main/java/com/example/backoffice/global/jwt/JwtAuthenticationFilter.java) · [BackOffice JWT 검증 필터](../../BackOffice/src/main/java/com/example/backoffice/global/jwt/JwtAuthorizationFilter.java) · [BackOffice Redis 토큰 저장소](../../BackOffice/src/main/java/com/example/backoffice/global/redis/repository/RefreshTokenRepository.java) · [BackOffice 쿠키 설정](../../BackOffice/src/main/java/com/example/backoffice/global/jwt/CookieUtil.java) · [BackOffice 로그아웃](../../BackOffice/src/main/java/com/example/backoffice/global/security/CustomLogoutHandler.java) · [BackOffice 프론트 인증 상태](../../backoffice_front/src/features/auth/context/AuthContext.js)

[MeMeowHub 사용자 저장 매퍼](../user/infra/user-ddb/src/main/java/com/memecommerce/user/infra/ddb/mapper/UserRecordMapper.java) · [MeMeowHub 세션 Authorizer](../user/adapters/lambda-auth-refresh/src/main/java/com/memecommerce/user/adapters/lambda/auth/session/SessionAuthorizerHandler.java) · [MeMeowHub 세션·KMS 구현 검토](review-notes.md#5-cognito-로그인과-서버-세션-인가)

**이 방식을 선택한 배경.** 개인정보보호위원회가 발표한 무신사 사례에서는 비회원이 다른 회원의 배송지 정보를 열람할 수 있었고, SK텔레콤 사례에서는 가입자 정보와 유심 인증키 등이 유출됐다. 무신사 사례에서는 **데이터를 요청한 사용자가 해당 리소스에 접근할 권한이 있는지**, SK텔레콤 사례에서는 **인증 비밀정보를 어디에 저장하고 누가 접근할 수 있는지**를 각각 점검해야 한다는 교훈을 얻었다. MeMeowHub는 Kakao 비밀번호를 앱에서 다루는 범위를 줄이고, 갱신 토큰은 서버에서 암호화해 저장하며, 배송지가 포함된 주문 상세 조회에서는 업무 코드가 주문 소유권을 확인하도록 했다. [MeMeowHub 주문 상세 소유권 검사](../order/app/order-query-app/src/main/java/com/memecommerce/order/app/query/policy/GetOrderPolicyImplV1.java) · [개인정보위 무신사 배송지 정보 사고 조사 결과](https://pipc.go.kr/np/cop/bbs/selectBoardArticle.do?bbsId=BS074&mCode=C020010000&nttId=8958) · [개인정보위 SK텔레콤 유출사고 조사 결과](https://pipc.go.kr/np/cop/bbs/selectBoardArticle.do?bbsId=BS074&mCode=C020020000&nttId=11453)

**속도와 보안의 절충.** 로그인과 세션 갱신에서 외부 호출로 응답 시간이 늘어날 수 있더라도, 앱이 직접 보관하는 인증 비밀정보를 줄이고 토큰과 업무 데이터의 보호 책임을 명확히 하는 쪽을 우선했다. 일반 보호 API는 세션 조회 경로를 따로 두어 비용을 제한했다. 두 프로젝트의 응답 속도를 같은 조건에서 비교한 실측값은 없으므로, 면접에서는 로그인·갱신·보호 API의 추가 호출 구간을 구분해 설명한다. [인증 지연과 폐기 검증 항목](review-notes-questions.md)

### API 인증 면접 포인트

![MeMeowHub API 인증 흐름과 설계 선택. Cognito 로그인 후 쿠키 세션을 발급하고, Lambda Authorizer에서 보호 요청을 검증합니다. 갱신과 로그아웃, 캐시와 권한 반영, 비용과 지연, JWT Authorizer 대안을 정리했습니다.](assets/api-authentication-interview.png)

[인증 구현 검토 노트](review-notes.md#5-cognito-로그인과-서버-세션-인가) · [재현 및 측정 실습](review-notes-questions.md) · [Cognito 요금](https://aws.amazon.com/cognito/pricing/) · [HTTP API JWT Authorizer](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-jwt-authorizer.html)

### 파일 업로드와 Presigned URL

브라우저가 보내는 **서로 다른 두 HTTP 요청**이다. 예를 들어 3 MB 이미지의 이름·MIME·크기를 담은 JSON은 백엔드로 가고, 3 MB의 파일 바이트는 발급된 URL로 S3에 간다.

~~~text
1. 업로드 권한 발급
   브라우저 → API Gateway → File Lambda    POST /v1/uploads/presign · 파일 정보 JSON
   File Lambda → 브라우저                 Presigned URL · 객체 키 · 필요한 헤더

2. 파일 전송
   브라우저 → S3                          PUT Presigned URL · 파일 바이트
   S3 → 브라우저                          객체 저장 결과
~~~

1. **발급 요청** — 프론트가 `POST /v1/uploads/presign`에 파일 이름·유형·MIME·크기와 작업 정보를 보낸다. 인증된 요청을 받은 File Lambda는 메타데이터와 작업 조건을 검증하고 대상 버킷과 객체 키를 결정한다.
2. **URL 발급** — Lambda가 AWS SDK의 `S3Presigner`로 특정 객체의 `PUT` 요청에 서명한다. 프론트는 **Lambda의 응답**에서 작업 식별자와 파일별 URL·객체 키·서명된 헤더를 받는다. 코드의 서명 유효기간 설정은 10분이다.
3. **직접 업로드** — 브라우저가 받은 URL로 파일 바이트와 필요한 헤더를 S3에 직접 보낸다. S3는 서명·만료·서명된 헤더와 요청 권한을 확인하고 객체 저장 결과를 응답한다. `Content-Type` 등 서명에 포함된 값은 발급 시의 조건에 맞아야 한다. 파일 내용이 업무상 허용되는지는 별도 검증 문제다.
4. **업무 처리** — 상품·이모지 초안은 URL을 발급할 때 업로드 작업을 Outbox에 기록하고, 비동기 소비자가 예상 객체들이 S3에 있는지 확인한 뒤 생성 작업을 진행한다. 판매자 전환 서류처럼 PUT 이후 별도의 파일 등록 API를 호출하는 흐름도 있다.

[프론트 요청과 PUT 구현](../../multi-module-project-front/prod-frontend/src/features/files/api/presignUploads.ts) · [File 발급 서비스](../file/app/file-app/src/main/java/com/memecommerce/file/app/FileApplicationServiceImplV1.java) · [Outbox 객체 확인](../file/infra/file-event-infra/src/main/java/com/memecommerce/file/infra/event/service/FileOutboxProcessorServiceImplV1.java) · [S3 Presigned URL 업로드](https://docs.aws.amazon.com/AmazonS3/latest/userguide/PresignedUrlUploadObject.html)

**면접 포인트**는 업로드 권한과 파일 전송을 분리한 이유다. 서버가 로그인·파일 정책을 검사해 짧은 유효기간의 PUT 권한을 발급하고, 파일 바이트는 S3로 직접 보내 API Gateway와 Lambda를 파일 전송 경로에서 뺐다. 발급 성공, S3 저장 성공, 상품 등록 성공의 세 시점을 설명하면 설계가 구체적이다. [S3 서명 URL의 유효기간과 사용 범위](https://docs.aws.amazon.com/AmazonS3/latest/userguide/using-presigned-url.html)

[Presigned URL 면접 질문과 분리된 답안](interview-questions.md)

### 타임세일 운영 제어와 Python의 역할

주문·결제·재고의 업무 처리는 Java 17 Lambda가 담당한다. 타임세일 스택의 **Dispatcher**는 어떤 주문·결제 백엔드로 요청을 보낼지 결정하고, **Controller**는 행사 준비·활성·종료 상태를 관리한다. 두 제어 함수는 Python 3.12 Lambda다. 이모지 주문 Blue–Green 테스트의 Router Lambda도 별도 Python 함수다. 저장소에서 확인되는 결정은 제어 함수를 업무 구현과 별도 배포 단위로 둔 것이다. Python을 선택한 당시 이유나 Java 대비 성능·비용 비교는 확인되지 않아 면접에서는 언어 선택보다 이 책임 경계를 설명한다. [타임세일 스택](../infra/cfn/promotion/time-sale-routing.yml) · [타임세일 운영 절차](../scripts/time-sale/README.md) · [Blue–Green 라우터 스택](../infra/cfn/order/emoji-item-order-blue-green.yml)

타임세일에서는 행사 중 **행사 주문만 Burst로**, 일반 주문은 Normal로 보낸다. 행사 주문의 접수 경로를 기록해 행사 종료 후에도 같은 경로에서 기존 요청의 조회·재시도·결제를 이어간다. 아래 Blue–Green 테스트는 **행사 여부 대신 전환 단계**로 신규 이모지 주문을 어느 버전에서 받을지 결정한다.

### 일반 주문 인프라

![일반 주문 인프라. 주문 준비 Lambda가 단일 PRODUCT 요청을 SQS FIFO에 접수해 202를 반환하고, 그 외 지원 요청은 동기로 주문을 준비해 200을 반환합니다. 비동기 요청은 상태 조회 Lambda에서 확인합니다.](assets/normal-order-infrastructure.png)

단일 `PRODUCT` 요청은 상품 ID를 FIFO 그룹으로 사용하고, 소비 Lambda가 주문을 준비한 뒤 접수 상태를 갱신한다. 동기 응답의 `200`과 비동기 응답의 `202`는 주문 준비 시점에 대한 보장이 다르다. [일반 주문 핸들러](../order/adapters/lambda-prepare/src/main/java/com/memecommerce/order/adapters/lambda/prepare/PrepareOrderLineHandler.java) · [주문 API 명세](backend-api-spec.md#order)

### Best Practice 폭주 주문 인프라

![Best Practice 이모지 주문 폭주 인프라. 전용 API, 온디맨드 접수·재시도 저장소, 구매자·이모지 단위 FIFO 그룹, 소비 Lambda, 발행 복구와 DLQ 대조 경로입니다. Session, Catalog, Orders, Order Outbox는 공유합니다.](assets/best-practice-burst-order-infrastructure.png)

이모지 주문 접수·상태 조회·소비는 전용 스택에서 처리한다. 소비 매핑의 템플릿 기본값은 배치 10과 최대 동시성 32다. `202` 이후 상태 조회와 공용 Order API로 주문 생성을 확인한다. [Best Practice 스택](../infra/cfn/order/best-practice-emoji-item-order.yml) · [배포 및 검증 절차](../scripts/burst-best-practice-emoji-item/README.md)

[주문 처리 실무 면접 질문과 답변](interview-questions.md#memeowhub-실무-면접-질문)

### General에서 Best Practice로 전환하는 주문 인프라

![General과 Best Practice의 주문 인프라, 신규 접수 전환, 롤백과 드레이닝](assets/emoji-order-blue-green.png)

**Blue와 Green은 동시에 준비해 두고, 새 접수가 들어갈 목적지만 전환한다.** Blue는 현재의 General, Green은 준비한 Best Practice다. 별도 테스트 API의 Router Lambda가 요청의 `Idempotency-Key`와 단계에 따라 백엔드를 선택하고, 요청 ID별 목적지를 DynamoDB에 기록한다. 주문 상세 조회에는 공용 Order API를 사용한다.

1. **Prepare** — Green을 먼저 배포하고 접수·조회 준비 상태를 확인한다. 새 주문은 계속 Blue로 들어간다.
2. **Promote** — 새 주문의 목적지를 Green으로 바꾼다. Promote 전에 Blue에서 받은 요청은 재시도와 상태 조회도 Blue로 간다.
3. **Rollback** — 되돌릴 때는 새 주문을 다시 Blue로 받는다. Green에서 이미 받은 요청은 Green에서 마무리한다.
4. **Finalize** — 롤백 후 대기하고 Green의 큐·DLQ와 미완료 접수·재시도를 확인한다. 완료 확인 뒤에도 과거 요청의 상태 조회는 유지한다.

예를 들어 A 주문이 Promote 전에 Blue로 들어가고 B 주문이 Promote 후 Green으로 들어갔다면, 롤백 뒤의 신규 C 주문은 Blue로 간다. 그때도 A의 상태는 Blue에서, B의 상태는 Green에서 조회한다. 이 전환은 별도의 이모지 주문 테스트 URL에서 정의한 방식이다. [전환 운영 절차](../scripts/burst-best-practice-emoji-item/README.md) · [라우터 구현](../infra/runtime/emoji-order-blue-green/router.py)

| 항목 | Blue · General | Green · Best Practice |
| --- | --- | --- |
| 배포·저장 | 기존 Order 스택의 접수·조회·소비 Lambda와 접수·재시도 테이블 | 별도 HTTP API, 전용 Lambda·FIFO·DLQ와 온디맨드 접수·재시도 테이블 |
| FIFO와 소비 설정 | 이모지 단위 그룹, 배치 10 / 최대 동시성 10 | 구매자·이모지 단위 그룹, 배치 10 / 최대 동시성 32 |
| 운영 | 기존 발행 복구 | 전용 발행 복구·DLQ 대조, 함수 ZIP과 별도 AWS SDK Layer, live 별칭과 SnapStart |
| 공유 데이터 | Session·CommerceCatalog·Orders·Order Outbox를 사용 | 동일 저장소를 사용하며 배포 절차에서 네 테이블의 온디맨드 모드를 확인 |

표의 소비 설정은 템플릿 기본값이다. 롤백하면 신규 접수는 General로 돌아오고 Best Practice에 접수됐던 요청은 원래 경로에서 처리한다. 롤백 후 최소 120초가 지나고 FIFO·DLQ와 접수·재시도 테이블에 미완료 작업이 없을 때 Finalize한다. 과거 상태 조회는 계속 제공한다. [General 스택](../infra/cfn/order/order.yml) · [Best Practice 스택](../infra/cfn/order/best-practice-emoji-item-order.yml)

### 상품명 검색과 고객센터 상담

- **상품명 검색**은 정규화한 이름 키를 `SearchNameIndex`에서 조회해 정확 일치 후보를 가져오고, 상품명 벡터 검색에서 가져온 후보와 합친다. 유사 후보를 확인할 때는 질의와 상품명을 문자 2·3-gram 집합으로 만들고 **자카드 유사도(교집합 크기 ÷ 합집합 크기)**를 계산한다. 정확 일치와 검색어 전체 포함을 우선하고, 숫자 모델이 맞지 않는 후보도 걸러낸다. 자카드는 상품명의 문자 겹침을 검증하는 제한적인 방법이다. 글자 겹침이 적은 오타·동의어·표현 차이에는 재현율이 떨어질 수 있고, 후보 검색에 처음부터 포함되지 않은 상품을 찾기는 어렵다. [자카드 유사도 정의](https://scikit-learn.org/stable/modules/generated/sklearn.metrics.jaccard_score.html) · [프로젝트의 상품명 유사도 구현](../commerce-catalog/app/commerce-catalog-search-app/src/main/java/com/memecommerce/commerce/catalog/app/search/policy/CatalogTitleSimilarityPolicy.java) · [검색 전체 설계](../commerce-catalog/docs/catalog-vector-search-design.md)
- **고객센터 상담**은 로그인·결제·배송 등 이용 안내 문서에서 근거를 찾아 답변한다. 상품을 직접 찾아 달라는 요청은 `ChatbotSupportIntentPolicy`의 키워드·문구 규칙으로 감지해 상품 추천 화면으로 안내한다. 상품명이나 ‘이모지’ 같은 유형 단서만 있거나, ‘그거 있어요?’처럼 표현이 모호하면 의도 분기가 기대와 다를 수 있다. 특정 인덱스나 정해진 단어가 상담 요청의 필수 입력이라는 의미는 아니다. 상품 추천은 카탈로그의 별도 기능이며, 고객센터 안내는 지식베이스에서 인용 근거를 확보한 응답을 제공한다. [상담 의도 분기 구현](../chatbot/domain/chatbot-domain/src/main/java/com/memecommerce/chatbot/domain/policy/ChatbotSupportIntentPolicy.java) · [고객센터 API](../chatbot/docs/chatbot-api-documentation.md)

## 2. 프로젝트 기술

- **Frontend**
    - React 19.1.1, TypeScript 5.8, Vite 7.1, React Router 7.9
    - Fetch API, CSS, Pretendard
- **Backend**
  - Java 17, Python 3.12, Gradle 8.14.3
  - AWS SDK for Java v2, Jackson, Lombok, Jakarta Bean Validation
  - JUnit 5, Mockito
- **데이터 저장소**
  - Amazon DynamoDB, DynamoDB Streams
  - Amazon S3, Amazon S3 Vectors
- **AWS 인프라·운영**
  - AWS Lambda, Amazon API Gateway (HTTP API v2), Amazon Cognito, AWS KMS
  - Amazon SQS, Amazon EventBridge (Scheduler·Pipes), Amazon SNS, Amazon SES
  - Amazon CloudFront, Amazon Route 53, AWS Certificate Manager, Amazon CloudWatch
  - AWS CloudFormation, GitHub Actions, PowerShell
- **외부 연동·API 명세**
  - 카카오 로그인 (OIDC), Toss Payments, Amazon Bedrock
  - [OpenAPI 3.0](openapi/openapi.yaml), [백엔드 API 명세](backend-api-spec.md)

## 3. 기술적 의사결정

### 3.1 주문·PG 승인 간 정합성

- **S** 주문 준비와 외부 PG 승인이 여러 단계에 걸쳐 진행되어 중복 요청과 승인 직후 저장 실패가 주문·재고 상태를 어긋나게 할 수 있었다.
- **T** 동일 주문의 재고 반영을 한 번으로 제한하고 승인 결과가 불명확한 요청을 복구할 수 있어야 했다.
- **A** Burst 상품 주문의 주문·재고 예약·Outbox를 조건부 트랜잭션으로 기록했다. 서버 주문 금액으로 승인 요청을 검증하고 결과가 모호하면 PG 조회를 사용했다. Payment와 Outbox 저장 후 소비자가 주문 PAID와 예약 CONSUMED를 반영하게 했다.
- **R** 로컬 연계 검증 기록에서 관련 테스트 77개가 통과했다. 재전달, 중복·충돌 키, PG 승인 후 저장 실패 재시도를 포함했다. PG와 AWS SDK에는 테스트 대역이 사용됐다.

꼬리 질문은 PG 조회가 필요한 조건, 멱등 키가 같고 내용이 다른 요청, 예약 만료와 승인 경합이다. [로컬 연계 테스트](../payment/docs/burst-order-payment-local-tests.md) · [결제 흐름](../payment/docs/burst-payment-process.md)

### 3.2 Outbox의 재전달과 복구

- **S** DB 기록 이후 SQS 발행이 실패하면 후속 상태가 누락될 수 있었다. 결제 Outbox가 발행 실패 후 `FAILED`에 머물러 재전달에서도 건너뛰는 사례가 있었다.
- **T** 발행·소비 단계에서 재시도 가능한 상태를 보존하고 이미 반영된 업무 효과를 재실행에서 보호해야 했다.
- **A** 원본과 Outbox를 같은 쓰기에 담고, 발행 예외는 `PROCESSING → PENDING`, 소비 예외는 `PROCESSING → PROCESSED`로 복귀시켜 재전달이 이어지게 했다. FIFO 소비는 부분 실패 응답을 활용한다.
- **R** 발행 실패 후 다시 발행하고, 주문이 PAID인 상태에서 재전달돼도 재고를 중복 소비하지 않는 경로를 로컬 테스트로 확인했다.

꼬리 질문은 프로세스 강제 종료 시 선점 복구, DLQ 원인 조사와 redrive 전 대조, 사용자에게 보이는 최종 일관성의 시간차다. [Outbox 실패 재현](../payment/docs/burst-order-payment-local-tests.md)

### 3.3 상품명 검색과 자연어 추천

- **S** 상품명 질의에 설명만 비슷한 상품이 섞일 수 있고, 용도 기반 추천에는 제목에 질의 단어가 없는 상품도 유효하다.
- **T** 검색 의도별 후보 기준을 세우고 가격·옵션·공개 상태와 광고 노출 정책을 적용해야 했다.
- **A** `TITLE`과 `RECOMMENDATION` 문서를 분리했다. 상품명은 정확 이름 인덱스와 벡터 후보를 합쳐 문자 n-gram·자카드 정책으로 확인한다. 추천은 의미 후보를 활용한다. 두 경로 모두 최신 카탈로그를 검증하고 조건을 통과한 후보에만 부스트 순위와 광고 표시를 적용한다.
- **R** 상품 번호 불일치, 가격·옵션 불일치, 차단 상품 제외, 공급자 페이지를 넘는 부스트 정렬을 회귀 시나리오로 검증했다. 품질 개선률을 계산하려면 정답 상품을 갖춘 별도 평가 세트가 필요하다.

꼬리 질문은 정확도와 재현율의 균형, 색인 지연 중 누락, 후보를 합친 뒤 정렬하는 비용, 고객센터 생성 응답과 상품 Retrieve의 차이다. [카탈로그 검색 설계](../commerce-catalog/docs/catalog-vector-search-design.md) · [고객센터 RAG 설계](../chatbot/docs/chatbot-rag-design.md)

### 3.4 이모지 주문 병목과 FIFO 그룹 설계

- **S** General의 동일 이모지 요청이 같은 FIFO 그룹으로 몰렸고, 주문 테이블 쓰기 스로틀도 관측됐다.
- **T** 구매자별 중복 제어를 보존하면서 처리 병목을 줄이고, 접수율과 주문 확인율을 따로 측정해야 했다.
- **A** Cost Optimizer에서 구매자·이모지 단위로 그룹을 정의하고, 전용 접수 저장소와 Session·Catalog·Orders 등 공유 경로의 용량 구성을 조정했다. 실제 발송률, 큐 적체와 주문 행 확인을 함께 계측했다.
- **R** General의 50요청 시나리오 5회에서 202는 217/250건, 300초 내 주문 행은 40/250건이었다. 첫 1초 실제 발송은 평균 21.60건이었다. 별도 Cost Optimizer 실측 2회에서는 각 100 RPS를 2초 유지했고 각 200건의 주문 행을 확인했다. 두 실험의 발송 조건이 달라 동일 부하 개선율은 산출할 수 없다.

꼬리 질문은 메시지 그룹 수와 소비자 동시성의 관계, 사용자별 멱등성, 미확인 건의 후속 추적, 실제 PG 결제까지 포함한 측정 방법이다. [부하 관측과 표본 정의](../order/docs/burst-emoji-item-order-comparison.md) · [Cost Optimizer 운영](../scripts/burst-cost-optimizer-emoji-item/README.md)

### 3.5 타임세일의 시작·종료와 경로 고정

- **S** 행사 요청과 일반 주문이 동시에 들어오고, 행사 종료 뒤에도 행사 주문의 폴링·재시도·결제가 계속된다.
- **T** 판매 기간과 재고를 보호하면서 기존 접수번호의 처리 경로를 유지해야 했다.
- **A** 행사 전에 Burst 경로와 준비 상태를 점검하고 서버가 접수 시각을 검증하도록 했다. Dispatcher가 행사·사용자·멱등 키에 따라 처리 경로를 원장에 저장한다. 종료 시 신규 행사 접수를 막고 기존 주문의 후속 처리를 이어간다.
- **R** 준비·오픈·드레이닝·종료를 상태로 표현하고, 공개 API Mapping의 논리 ID를 유지하는 전환 절차가 코드·템플릿에 있다. AWS 운영 적용 여부는 환경별 배포 기록으로 확인한다.

꼬리 질문은 종료 직전 접수, 상품 행사 재고와 일반 재고, 다중 스택 전환 실패, 조기 종료와 디지털 권한 지급 확인이다. [타임세일 설계와 활성화 절차](../scripts/time-sale/README.md) · [라우팅 템플릿](../infra/cfn/promotion/time-sale-routing.yml)

### 3.6 카탈로그 검색 노출의 소유권

- **S** Product와 CommerceCatalog가 노출 필드를 함께 다루면 파일 비동기 생성과 원본 이벤트가 관리자의 검색 차단을 덮어쓸 수 있었다.
- **T** 상품 원본과 검색 노출 정책의 변경 책임을 명확히 하고 이벤트 재전달에서도 차단 상태를 유지해야 했다.
- **A** `searchable`과 `searchBoostScore`를 카탈로그 책임으로 옮겼다. 파일 생성과 이벤트 경로를 확인하고 관리자 검증, 조건부 상태 변경, 감사 정보, 재노출 방지 검증을 적용했다.
- **R** 기존 STAR 기록에는 변경 당시 관련 Java 테스트 124개와 데이터 이관 도구 Python 테스트 6개 통과가 남아 있다. 운영 데이터 이관 여부는 별도 실행 기록이 필요하다.

꼬리 질문은 조회 모델이 정책을 소유하도록 한 이유, 지연된 원본 이벤트의 우선순위, 마이그레이션 중 동시 수정을 보호하는 방법이다. [카탈로그 API](../commerce-catalog/docs/commerce-catalog-api-documentation.md) · [기존 STAR 상세](backend-interview-star-stories.md)

### 3.7 SPA 직접 진입과 배포 캐시

- **S** `/products/…`처럼 직접 접근한 URL은 S3에 대응 파일이 없다. 기존 배포를 찾는 기준은 `/prod/index.html`을 사용했지만 실제 오류 응답 경로는 `/index.html`이었다.
- **T** 페이지 새로고침이 가능하면서 새 릴리스의 HTML이 올바른 자산을 참조하도록 배포해야 했다.
- **A** 기존 배포를 alias 또는 S3 Origin Path로 찾아 기본 origin을 갱신한다. 두 상태를 SPA 엔트리로 매핑하고 에러 캐시 최소 TTL을 0으로 설정한다. 설정 변경 시 기존 세부 URL까지 무효화한다.
- **R** 직접 진입과 릴리스 갱신을 고려한 설정이 워크플로에 있다. 배포 후 해당 경로에서 HTML과 JS의 상태 코드·콘텐츠 타입을 함께 확인하면 SPA fallback이 자산 누락을 가리는지도 판단할 수 있다.

[프론트 배포 워크플로](../../multi-module-project-front/.github/workflows/deploy-prod-frontend.yml) · [BrowserRouter 라우트](../../multi-module-project-front/prod-frontend/src/App.tsx)

## 4. 트러블슈팅

| 증상 | 확인과 원인 | 대응과 확인 범위 |
| --- | --- | --- |
| PG 승인 후 내부 저장 실패 또는 응답 유실 | 결제 키·주문 ID로 PG 결과를 조회하고 Payment·Outbox·Order·Reservation 상태를 대조한다. | 승인 조회와 멱등성 검증으로 재시도하고 누락된 후속 단계만 이어간다. 로컬 대역의 실패 시나리오로 검증했다. |
| 결제 이벤트가 재전달되어도 후속 처리가 멈춤 | 발행 예외 뒤 Outbox가 `FAILED`에 머물렀고 발행기는 `PENDING`만 선점했다. | 발행 실패 시 `PENDING`으로 복귀하고 예외를 다시 전달한다. 다음 Stream 전달에서 발행·소비 완료까지 회귀 테스트했다. |
| 이모지 주문 202 비율에 비해 5분 내 주문 확인이 적음 | 요청 발생기의 실제 발송량, FIFO 활성 그룹, 소비 Lambda 동시성, Orders 쓰기 스로틀을 본다. General 표본에서 단일 그룹 순차 처리와 쓰기 제한이 함께 관측됐다. | Cost Optimizer의 그룹 구조·용량을 비교했다. 기한 내 미확인 건은 주문·DLQ·재시도 기록을 대조해 최종 결과를 확인한다. |
| 상품명 검색에 관련 없는 후보가 포함되거나 차단 상품이 남음 | 벡터 문서 유형과 원본 상품명 일치, 마지막 색인 시점, 최신 카탈로그 정책을 확인한다. | 이름·추천 문서를 구분하고 상품명 일치 정책과 최신 상태 검사로 걸러낸다. 오탐·차단 상품 재노출 회귀 시나리오가 있다. |
| 모델 가용성 조회가 가능해도 Bedrock 실제 호출 실패 | 가용성·계약 권한과 실제 Converse 응답을 함께 확인한다. Sonnet 전환 기록에는 계약 `PENDING`과 계정 접근 실패가 남아 있다. | 코드에서 대상 모델별 요청 형식을 검증하고, 계약 상태 해소 뒤 실제 호출까지 점검한다. 해당 기록의 Lambda 재배포는 보류 상태다. |
| 스택 삭제 후 KB 관련 리소스가 남아 재생성 단계에서 충돌 | CloudFormation의 `Retain` 리소스와 실제 S3·벡터 인덱스·KB 존재 및 소유권을 대조한다. | 기존 카탈로그 KB 재사용 사전 검사와 상품 KB 이관·재색인 기록이 있다. 새 상품 KB의 Ingestion 완료와 Retrieve 결과는 이관 문서에서 확인할 수 있다. |
| 이모지 설명이 카탈로그 Outbox 처리 중 거부됨 | 프론트 제출 규칙과 서버의 공통 텍스트 검증에서 해당 설명을 확인한다. 실패 사례의 정상 마침표를 포함한 설명이 회귀 입력으로 남아 있다. | 설명 부호 허용 범위를 맞추고 입력 원문을 유지한 채 검증한다. 로컬 프론트 회귀 테스트에서 해당 설명의 통과를 확인했다. |
| SPA 직접 진입·이미지 업로드에 403 또는 404 | SPA는 CloudFront Origin Path·OAC와 엔트리 객체를 확인한다. 업로드는 오류가 서명 발급·S3 PUT·완료 등록 중 어디서 발생했는지 먼저 확인한다. | SPA는 직접 경로와 자산 응답을 점검한다. 업로드는 URL 만료·요청 헤더/CORS·객체 키를 확인하고 실패 지점에 맞춰 재시도한다. 이 행은 코드 기반 진단 절차다. |

[결제 회귀 기록](../payment/docs/burst-order-payment-local-tests.md) · [이모지 주문 실측](../order/docs/burst-emoji-item-order-comparison.md) · [카탈로그 검색 설계](../commerce-catalog/docs/catalog-vector-search-design.md) · [Bedrock 모델 전환 기록](../chatbot/docs/sonnet55-migration.md) · [상품 KB 이관 기록](../chatbot/docs/commerce-catalog-kb-migration.md) · [서버 텍스트 검증](../common/contract/src/main/java/com/memecommerce/common/contract/ContentTextAssert.java) · [프론트 입력 회귀 테스트](../../multi-module-project-front/prod-frontend/src/utils/contentTextPolicy.test.mjs)

## 5. V2 개발 제안

| 우선순위 | 개발 항목 | 완료 기준 |
| --- | --- | --- |
| P0 | 주문·결제 대사와 복구 | 접수 ID·주문 ID·PG 결제 키를 추적하고 승인 후 내부 상태 불일치를 탐지한다. DLQ 재처리와 대사 작업이 중복 청구·재고 차감을 만들지 않는지 장애 주입으로 확인한다. |
| P0 | 타임세일 검증과 롤백 | 환경별로 일반·행사 주문을 함께 검증하고 종료 직전 접수, 동시 승인과 재고 대조, 종료 후 조회·결제, 경로 전환 실패와 복구를 스테이징에서 재현한다. |
| P0 | 프론트·백엔드 계약 및 핵심 E2E | 인증·권한, 파일 업로드, 카트→체크아웃→주문 상태, 행사 202→조회, 취소·환불에 대한 계약·브라우저 테스트를 CI에 추가한다. |
| P1 | Personalize 모듈과 개인화 조회 DB | 내 주문·프로모션·상품 요약과 마이페이지의 조회 모델을 단계적으로 전환한다. 원본 대사, 반영 지연, p95, 사용자별 데이터 접근과 비용을 검증한다. |
| P1 | 서버리스 비용·지연 실험 | 동일 발송률, 조회 방식, 관측 기한과 시작 조건에서 General·Cost Optimizer·Best Practice를 비교한다. 완료율, 접수→주문 확인 p95, 큐 적체, 성공 주문당 비용을 기록한다. |
| P1 | 검색·추천과 상담 품질 | 정확 이름·오타·상품 번호·용도·옵션·차단 상품 질의로 평가셋을 만든다. Precision@K·Recall@K·NDCG@K, 검색 지연과 색인 신선도를 추적하고 상담은 인용 근거와 답변 실패율을 측정한다. |
| P1 | 운영 인프라 수명주기 | IAM과 리소스 사전 점검, 보존 리소스 재사용·import 기준, 환경별 스택과 API Mapping 상태, 배포 후 스모크 테스트를 자동화한다. |
| P2 | 판매자 운영과 프로모션 분석 | 준비 화면의 실제 지표·권한 계약을 설계한다. 상품별 주문·취소·환불과 광고 노출→클릭→결제의 집계 정의를 세우고, 신뢰할 수 있는 데이터가 확보된 지표부터 화면에 제공한다. |

### V2 Personalize 모듈과 개인화 조회 DB

현재 `my-page`는 User·Cart·Product·Promotion·Emoji·MemeEmoji·Order 조회 포트를 요청마다 순차 호출해 프로필, 항목별 건수, 최근 주문을 조합한다. 내 주문·프로모션·상품 목록도 각각의 도메인 조회 경로를 사용한다. [현재 MyPage 조합 서비스](../my-page/app/my-page-app/src/main/java/com/memecommerce/mypage/app/MyPageApplicationServiceImplV1.java) · [기존 API 명세](backend-api-spec.md)

V2에서는 `personalize` 모듈이 **사용자별 요약과 목록을 제공하는 읽기 모델**을 소유하도록 제안한다. Order·Promotion·Product는 주문·승인·상품 상태 변경과 원본 데이터의 책임을 가진다. 각 도메인이 발행한 Outbox 이벤트를 소비해 전용 DynamoDB에 구매자·판매자·요청자별 요약, 목록과 마이페이지에 필요한 건수·최근 항목을 저장한다. 공개 상품·프로모션 목록과 결제·환불·권한 검증은 각각의 원본 경로를 사용한다. 첫 범위는 주문 요약과 마이페이지 일부로 잡고, 프로모션·내 상품·기타 마이페이지 지표는 검증 후 확장한다.

| 의사결정 | 얻는 점 | 비용과 보완책 |
| --- | --- | --- |
| 동기 조회 조합을 사용자별 읽기 모델로 이동 | 마이페이지 요청의 원본 조회 횟수와 하위 도메인 지연에 대한 의존을 줄이고 읽기 용량을 독립 조정할 수 있다. | 이벤트 지연으로 최신 주문·승인 상태가 늦게 보일 수 있다. 최신성이 필요한 결제 직후·수정 직후 화면은 원본 응답이나 상세 API를 사용하고, 요약 지연을 지표로 관측한다. |
| 사용자와 엔티티별 요약 복제 | 요청마다 카운트·최근 내역을 조합하는 비용을 줄이고 화면 요구에 맞게 정렬·커서를 설계할 수 있다. | 이벤트 발행·소비, DB 쓰기·저장과 인덱스 비용이 늘어난다. 사용자·뷰 종류·정렬 키로 접근 패턴을 잡고, 사용자가 집중되는 키와 단일 집계 항목의 쓰기 경합을 부하 테스트한다. |
| 이벤트 기반 프로젝션을 운영 | 원본 쓰기 경로와 조회 장애의 영향을 분리하고 이력으로 읽기 모델을 다시 만들 수 있다. | 중복·역순과 누락, 이벤트 스키마 변경, DLQ와 백필 관리가 생긴다. 원본 ID·버전 조건으로 오래된 이벤트를 방지하고 이벤트 ID 멱등성을 적용한다. 카운터는 이전→이후 상태 전이를 조건부로 적용하며, 삭제 표시와 스냅샷 대사·재구축을 검증한다. |
| 사용자별 접근 제어 | 세션의 `sub`와 역할에서 조회 키를 정하고 사용자별 데이터를 필요한 범위만 제공할 수 있다. | 역할 변경·계정 삭제 후 복제 데이터가 남을 수 있다. 연락처·주소는 읽기 모델에서 제외하고 필요 화면에서 원본을 조회한다. 구매자·판매자 뷰를 구분하고 탈퇴·권한 변경 이벤트와 교차 사용자 접근 테스트를 둔다. |

전환은 **기존 API 응답 계약 유지 → 스냅샷 백필과 변경 이벤트 반영 → 샤도 조회로 비교 → 기능 플래그로 단계 전환** 순서로 진행한다. 최신성 기준 시점과 버전으로 백필과 실시간 이벤트의 경합을 제어한다. 기존과 새 경로의 건수·상태·커서 결과, p95 응답 시간, 이벤트 반영 지연, 읽기·쓰기 비용을 함께 측정하고 전환 기준을 잡는다. 불일치나 지연이 커지면 기존 조회 경로로 되돌린다.

**면접 답변 예시**

> 마이페이지가 여러 도메인에서 프로필과 집계 값을 요청마다 조합하고 있습니다. V2에서는 주문·프로모션·상품의 사용자별 요약을 Personalize 읽기 모델로 모아 동기 조회 비용을 줄이려 합니다. 대신 복제 지연과 재처리 비용을 부담하므로 결제·환불처럼 즉시 정확해야 하는 판단은 원본에 둡니다. 기존 API를 유지한 채 주문 요약부터 샤도 조회해 응답 p95, 원본 대사 결과와 추가 쓰기 비용을 확인하겠습니다.

면접에서 수치를 인용할 때는 분모, 시나리오, 관측 종료 조건을 같이 말한다. 특히 `HTTP 202 접수 → 주문 준비 또는 주문 행 확인 → PG 승인 → 주문·권한 후속 완료`의 각 단계는 별도로 측정한다. 개인 기여를 설명할 때는 직접 판단한 대안, 수정한 코드, 실행한 검증, 배포·운영 확인 범위를 구체적으로 짚는다.
