# MeMeowHub 백엔드 주요 기능 흐름

[백엔드 현행 정리](backend-overview.md)

## 로그인과 요청 인가

1. Cognito User Pool이 Kakao OIDC 로그인을 중계한다. Auth 콜백 Lambda가 authorization code를 토큰으로 교환하고 사용자와 서버 세션을 연결한다.
2. 브라우저에 `sessionId` 쿠키를 발급한다. DynamoDB Session 테이블은 세션 식별자 해시와 만료 시각, 사용자 정보, 암호화된 refresh token을 저장한다.
3. 보호 경로의 Lambda Authorizer가 세션을 확인하고 사용자 식별자와 역할을 업무 Handler에 전달한다. Handler와 애플리케이션은 주문 소유권, 관리자 권한 등 작업별 조건을 적용한다.

연동 시 Gateway 인가와 Handler 자체 인증을 함께 확인한다. 예를 들어 Gateway 인가가 `None`인 경로에도 쿠키나 웹훅 자격 증명을 검사하는 Handler가 있을 수 있다. [인증 스택](../infra/cfn/user/auth.yml) · [사용자 API 스택](../infra/cfn/user/user.yml) · [세션 스택](../infra/cfn/session/session.yml) · [API 명세](backend-api-spec.md)

## 상품 주문, 결제와 재고

| 단계 | 처리 및 상태 |
| --- | --- |
| 주문 접수 | 일반 실물 상품의 단일 `PRODUCT` 요청은 `POST /v2/orders/prepare`에서 SQS FIFO로 접수되고 `202 Accepted`를 반환한다. 클라이언트는 `GET /v2/orders/prepare/queue/{id}`에서 접수 상태를 조회한다. 지원되는 다른 요청은 동기 준비 경로를 사용할 수 있다. |
| 주문 준비 | 상품·옵션의 판매 조건과 재고를 확인한다. 조건부 DynamoDB 트랜잭션에서 주문 `PAYMENT_PENDING`, 재고 예약 `HELD`, 옵션 수량 변경과 만료 Outbox를 기록한다. |
| 결제 승인 | Payment는 주문 소유권과 서버 측 주문 총액을 바탕으로 PG 승인을 검증한다. 승인 결과와 결제 완료 Outbox를 함께 저장하고, 후속 소비자가 주문과 예약 상태를 반영한다. |
| 승인 후속 처리 | 결제가 확정되면 주문은 `PAID`, 예약은 `CONSUMED`가 된다. 실물 상품은 예약 수량과 총재고를 차감하고, 디지털 상품은 구매 권한 부여 흐름을 거친다. |
| 실패·취소·만료 | 미결제 취소나 만료 시 점유를 해제하고 판매 가능 수량을 복구한다. 결제 확정과 만료가 겹치면 주문 상태와 PG 결과를 확인한 뒤 처리한다. 확정 전에는 예약을 유지하고 재시도할 수 있다. |

주문 준비의 `202`는 큐 접수를 의미한다. 접수 응답, 주문 생성, PG 승인, 최종 주문 상태 갱신은 서로 다른 시점에 일어난다. 승인 응답이 불명확하거나 승인 후 저장이 실패한 경우에는 주문 상태와 기존 승인 결과를 확인하고 같은 멱등키와 결제 키로 재시도하는 흐름을 사용한다. [주문 API](backend-api-spec.md#order) · [상품 주문과 재고 흐름](../order/docs/product-order-inventory-flow.md) · [Burst 결제 승인](../payment/docs/burst-payment-process.md) · [디지털 구매 권한 스택](../infra/cfn/emoji-item-entitlement/emoji-item-entitlement.yml)

## 파일 업로드와 카탈로그 반영

1. 클라이언트가 `POST /v1/uploads/presign`으로 파일 메타데이터와 작업 정보를 제출한다. File Lambda가 조건을 검증하고 객체 키와 서명된 PUT URL을 발급한다.
2. 클라이언트는 발급받은 헤더와 파일 본문으로 S3에 직접 PUT한다. 상품·이모지 초안 생성 경로에서는 비동기 작업이 예상 객체의 저장을 확인한 뒤 도메인 후속 처리를 이어간다.
3. 상품 승인이나 재고 변경으로 카탈로그에 반영할 값이 생기면 Outbox 이벤트를 전달한다. 카탈로그 소비자가 최신 공개 목록과 상세 조회에 쓰이는 데이터를 갱신한다. 재고 변경이 목록에 반영되기까지 시간차가 있으므로 실제 주문 준비에서도 옵션 재고를 검증한다.

[파일 API](backend-api-spec.md#file) · [상품 초안 파일 보상 처리](../product/docs/file-draft-compensation.md) · [카탈로그 스택](../infra/cfn/commercecatalog/commerce.catalog.yml)

## 검색, 추천과 고객센터

- 상품명 검색은 DynamoDB 이름 인덱스의 정확 일치 후보와 상품명 벡터 후보를 합친다. 현재 공개 상태·옵션·가격 및 이름 유사도를 확인한 뒤 정렬한다.
- 키워드 추천은 설명·카테고리·태그를 포함한 추천 문서를 대상으로 Bedrock 및 S3 Vectors의 의미 검색을 사용한다. 응답에 포함하기 전에 최신 카탈로그 조건을 다시 확인한다.
- 고객센터 상담은 이용 안내 지식베이스에서 답변 근거를 찾는다. 상품을 찾으려는 요청으로 판별하면 상품 추천 기능으로 안내한다.

[카탈로그 검색·추천 설계](../commerce-catalog/docs/catalog-vector-search-design.md) · [고객센터 API](../chatbot/docs/chatbot-api-documentation.md)

## 비동기 전달과 운영 경로

- 주문·결제·재고·파일처럼 후속 작업이 필요한 흐름은 Outbox와 Streams, SQS를 조합한다. 트랜잭션을 사용하는 흐름은 원본과 Outbox를 함께 기록한다. 조건부 쓰기와 처리 상태는 재전달 시 중복 반영을 방지하는 데 쓰인다. [AWS 비동기 구성](aws-infrastructure.md#데이터-저장과-비동기-처리)
- 타임세일 라우팅은 행사 접수에 사용할 처리 경로를 기록해 행사 종료 뒤에도 기존 주문의 조회·재시도·결제를 이어가도록 구성했다. Burst, 비용 최적화, 이모지 주문 Blue–Green은 전용 템플릿과 운영 절차를 가진다. [타임세일 운영](../scripts/time-sale/README.md) · [이모지 주문 전환 절차](../scripts/burst-best-practice-emoji-item/README.md)
- Notification은 인앱 알림과 읽음 상태를 관리한다. 이메일 경로는 별도 Outbox 전달, 발송 예약, SES 전송과 처리 상태 기록으로 구성된다. [이메일 처리 흐름](../notification/docs/notification-email-process.md)
