# MeMeowHub 백엔드 현행 정리

백엔드 저장소의 현재 작업 트리에서 Gradle 설정, Java 코드, CloudFormation 템플릿과 GitHub Actions 워크플로를 확인했다. 실제 AWS 배포 상태, 활성화된 라우팅, API 응답은 환경별 확인이 필요하다.

MeMeowHub는 실물 상품과 디지털 이모지를 판매하고, 밈모지 제작 요청과 게시글·댓글·리액션을 지원한다. Java 17과 Gradle 8.14.3으로 구성한 멀티 모듈 서버리스 백엔드다. 도메인별 API Gateway HTTP API v2가 Lambda를 호출하고, DynamoDB가 업무 상태를 저장한다. 후속 처리는 DynamoDB Streams, SQS, EventBridge로 이어진다. 파일은 S3에 저장한다. [Gradle 공통 설정](../build.gradle) · [Gradle Wrapper](../gradle/wrapper/gradle-wrapper.properties) · [AWS 인프라 상세](aws-infrastructure.md)

## 모듈 지도

| 모듈 | 업무 책임 |
| --- | --- |
| `user`, `session` | Cognito 기반 로그인, 사용자 정보와 권한, 서버 세션 조회·갱신·폐기 |
| `product`, `inventory`, `reservation` | 상품과 옵션의 원본, 옵션별 재고, 주문에 따른 재고 점유·만료·반환 |
| `commerce-catalog`, `commerce-catalog-outbox` | 공개 목록·상세·검색·추천의 조회 데이터와 판매 및 검색 노출 정책, 원본 도메인에서 카탈로그로 전달하는 이벤트 계약과 저장 |
| `commerce-metric` | 커머스 지표 저장·조회에 사용하는 공용 포트와 구현 |
| `cart`, `order`, `payment` | 장바구니, 주문 접수·준비·조회·취소·배송·환불, PG 승인과 결제 후속 처리 |
| `promotion` | 프로모션 등록·검수·성과 집계, 타임세일 일정 및 운영 흐름 |
| `emoji`, `meme-emoji`, `emoji-item-entitlement` | 이모지 관리, 밈모지 요청·검수·등록, 구매한 디지털 상품 이용 권한 |
| `meme`, `post`, `comment`, `reaction` | 밈 등록·공개 스냅샷, 게시글·댓글·대댓글·상품 후기, 대상별 리액션 |
| `file`, `notification`, `my-page`, `chatbot` | 파일 업로드와 후속 처리, 인앱 알림·이메일, 사용자별 정보 집계, 이용 안내 문서 기반 고객센터 상담 |
| `common`, `platform` | 공통 타입·에러·계약, HTTP·인증·직렬화 도구, AWS 클라이언트 및 인프라 지원 |

모듈과 어댑터의 정확한 Gradle 경로는 `settings.gradle`의 `include`와 `project(...).name` 설정에서 확인한다. 이름을 바꾼 어댑터는 디렉터리 이름과 Gradle 태스크 경로가 다를 수 있다. [Gradle 모듈 설정](../settings.gradle)

## 요청 처리 구조

1. API Gateway가 HTTP 메서드와 경로를 Lambda에 연결한다. 보호 경로는 Session Authorizer를 거친다.
2. `adapters/lambda*`의 Handler가 본문·경로·쿼리를 읽고, `api`의 DTO와 Converter를 거쳐 애플리케이션 요청으로 변환한다.
3. `app`이 유스케이스와 정책을 조율한다. `domain`은 엔티티와 도메인 상태·규칙을 관리하고, `port`는 애플리케이션과 인프라 사이의 계약을 제공한다.
4. `infra`가 DynamoDB, S3, SQS 등 외부 시스템과 통신한다. `wiring`이 구현을 조립하고, 다른 도메인은 필요한 조회·명령을 `*-export` 포트를 통해 호출한다.

대부분의 JSON API는 `StandardResponse`를 사용한다. 비동기 접수의 `202 Accepted`, 삭제의 `204 No Content`처럼 응답 형태나 상태 코드가 다른 경로는 각 API의 계약을 확인한다. 프론트 연동 시 CloudFormation의 `ApiMapping`·`RouteKey`에서 공개 경로와 Gateway 인가 모드를 확인한 뒤 Handler, 요청 DTO, 응답 DTO에서 세부 계약을 확인한다. [모듈 책임과 의존 규칙](../AGENTS.md) · [Handler 규칙](handler-conventions.md) · [백엔드 API 명세](backend-api-spec.md) · [OpenAPI 실행 방법](openapi/README.md)

## 이어서 읽기

- 주문·결제·재고, 파일·카탈로그, 인증·알림 흐름은 [주요 기능 흐름](backend-flows.md)에서 확인한다.
- 로컬 빌드, Lambda 패키징, CloudFormation 배포와 점검은 [빌드·배포 및 운영 확인](backend-build-deploy.md)에서 확인한다.
