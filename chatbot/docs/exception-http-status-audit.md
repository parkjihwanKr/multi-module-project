# 예외 코드 HTTP 상태 검토

전체 도메인의 app 정책과 domain ExceptionCode를 대조했다. 공통 GlobalExceptionCode도 함께 점검했다.

- 정책·예외 코드 대상: 163개 파일 / 20개 도메인.
- HTTP 상태를 명시한 예외 enum: 21개 / 예외 항목 427개. 모든 상수의 파싱 누락이 없는지 확인했다.
- 의미에 맞게 상태 변경: 90개 항목.
- 예외의 상태를 그대로 응답하도록 변경한 Handler: 91개.

## 상태 결정 기준

| 상태 | 적용 기준 |
| --- | --- |
| 400 | 필수 입력·형식·지원하지 않는 선택값·잘못된 대상 조합 |
| 401 | 인증이 없거나 유효하지 않음 |
| 403 | 인증된 사용자에게 소유권·역할·사용 권한이 없음 |
| 404 | 요청한 리소스가 없음 |
| 409 | 현재 상태·중복·버전·재고·예약 상태와 요청이 충돌 |
| 429 | 인증 등 요청 빈도 제한 |
| 500 | 내부 구성·직렬화·저장소 연동 오류 |
| 502 | 외부 서비스 요청 실패 |

HttpStatus 숫자만으로 정책을 추정하지 않았다. 모호한 내부 필수 객체 검증은 일괄 변경하지 않았고, 권한·입력 조건이 함께 사용되는 공용 코드도 임의로 세분화하지 않았다. 공개 오류 코드 문자열은 유지했다.

## 실제 응답 경로

BusinessException은 생성 시 enum의 HTTP 상태를 이미 보관한다. 기존 Handler의 DomainErrorHttpMapper는 PRODUCT-001처럼 숫자가 붙은 오류 코드를 500으로 추측하거나 권한 오류를 401로 잘못 바꿀 수 있었다. 변경한 Handler는 getStatus()를 직접 사용한다. 기존 문자열 기반 mapper는 호환용으로 남겼지만 현재 해당 호출은 제거했다.

검색 Handler 회귀 테스트는 같은 숫자형 오류 코드를 사용하면서 400·401·403·404·409·429·500·502가 응답까지 유지되는지 확인한다.

## 변경 내역

| enum | 항목 | 이전 | 변경 |
| --- | --- | --- | --- |
| CommentExceptionCode | `PATCH_CONTEXT_REQUIRED` | FORBIDDEN | BAD_REQUEST |
| CommentExceptionCode | `PATCH_COMMENT_ID_MISMATCH` | FORBIDDEN | BAD_REQUEST |
| CommentExceptionCode | `DELETE_CONTEXT_REQUIRED` | FORBIDDEN | BAD_REQUEST |
| CommentExceptionCode | `CREATE_REPLY_CONTEXT_REQUIRED` | FORBIDDEN | BAD_REQUEST |
| CommentExceptionCode | `PATCH_REPLY_PARENT_MISMATCH` | FORBIDDEN | BAD_REQUEST |
| CommentExceptionCode | `GET_REPLY_PAGE_CONTEXT_REQUIRED` | FORBIDDEN | BAD_REQUEST |
| CommentExceptionCode | `GET_REPLY_PAGE_PARENT_MISMATCH` | FORBIDDEN | BAD_REQUEST |
| CommentExceptionCode | `POST_DELETED_REQUEST_FORBIDDEN` | FORBIDDEN | CONFLICT |
| InventoryExceptionCode | `OUT_OF_STOCK` | FORBIDDEN | CONFLICT |
| InventoryExceptionCode | `ALREADY_EXISTS` | BAD_REQUEST | CONFLICT |
| InventoryExceptionCode | `NOT_ENOUGH_STOCK` | BAD_REQUEST | CONFLICT |
| MemeEmojiExceptionCode | `PENDING_STATUS` | BAD_REQUEST | CONFLICT |
| MemeEmojiExceptionCode | `ALREADY_DELETED_ITEM` | BAD_REQUEST | CONFLICT |
| MemeEmojiExceptionCode | `ALREADY_ACTIVE_STATUS` | BAD_REQUEST | CONFLICT |
| MemeEmojiExceptionCode | `SAME_DELETE_OR_RESTORE_REQUEST` | BAD_REQUEST | CONFLICT |
| MemeEmojiExceptionCode | `NOT_ALLOW_TRANSIT_STATUS` | BAD_REQUEST | CONFLICT |
| MemeEmojiExceptionCode | `DERIVATIVE_NOT_ALLOWED` | BAD_REQUEST | FORBIDDEN |
| MemeEmojiExceptionCode | `NOT_COMPLETED_PAYMENT` | BAD_REQUEST | CONFLICT |
| MemeEmojiExceptionCode | `ALREADY_DRAFT_COMPLETED_STATUS` | BAD_REQUEST | CONFLICT |
| MemeEmojiExceptionCode | `REQUEST_LIMIT_EXCEEDED` | BAD_REQUEST | CONFLICT |
| MemeEmojiExceptionCode | `ALREADY_REFUNDED_ITEM` | BAD_REQUEST | CONFLICT |
| CommerceCatalogOutboxExceptionCode | `NOT_CONNECT_DDB_TABLE` | BAD_REQUEST | INTERNAL_SERVER_ERROR |
| CommerceCatalogOutboxExceptionCode | `REQUIRE_DDB_TABLE` | BAD_REQUEST | INTERNAL_SERVER_ERROR |
| CommerceCatalogOutboxExceptionCode | `CONFLICT` | BAD_REQUEST | CONFLICT |
| MemeExceptionCode | `SAME_REQUEST_IS_DELETED` | BAD_REQUEST | CONFLICT |
| PaymentExceptionCode | `ALREADY_COMPLETED_STATUS` | BAD_REQUEST | CONFLICT |
| PaymentExceptionCode | `UNSUPPORTED_CURRENCY` | FORBIDDEN | BAD_REQUEST |
| EmojiExceptionCode | `PENDING_STATUS` | BAD_REQUEST | CONFLICT |
| EmojiExceptionCode | `ALREADY_DELETED_ITEM` | BAD_REQUEST | CONFLICT |
| EmojiExceptionCode | `ALREADY_ACTIVE_STATUS` | BAD_REQUEST | CONFLICT |
| EmojiExceptionCode | `SAME_DELETE_OR_RESTORE_REQUEST` | BAD_REQUEST | CONFLICT |
| EmojiExceptionCode | `REJECTED_STATUS_CANNOT_RESTORE` | BAD_REQUEST | CONFLICT |
| EmojiExceptionCode | `NOT_CHANGE_REVIEW_PENDING_STATUS` | INTERNAL_SERVER_ERROR | CONFLICT |
| EmojiExceptionCode | `NOT_ALLOW_UPDATE_STATUS` | INTERNAL_SERVER_ERROR | CONFLICT |
| InventoryReservationExceptionCode | `ALREADY_FINALIZED` | NOT_FOUND | CONFLICT |
| InventoryReservationExceptionCode | `ALREADY_HELD_DIFFERENT_IDEMPOTENCY_KEY` | NOT_FOUND | CONFLICT |
| InventoryReservationExceptionCode | `NOT_HELD_STATUS` | NOT_FOUND | CONFLICT |
| InventoryReservationExceptionCode | `EXPIRED` | NOT_FOUND | CONFLICT |
| InventoryReservationExceptionCode | `NOT_EXIST_STATUS` | NOT_FOUND | BAD_REQUEST |
| InventoryReservationExceptionCode | `ALREADY_COMPLETED_STATUS` | BAD_REQUEST | CONFLICT |
| InventoryReservationExceptionCode | `REUSE_FORBIDDEN_NEAR_EXPIRY` | BAD_REQUEST | CONFLICT |
| InventoryReservationExceptionCode | `RESERVED_QTY_IS_NOT_EQUAL` | BAD_REQUEST | CONFLICT |
| InventoryReservationExceptionCode | `IDEMPOTENCY_MISMATCH` | BAD_REQUEST | CONFLICT |
| InventoryReservationExceptionCode | `ALREADY_EXISTS` | BAD_REQUEST | CONFLICT |
| UserExceptionCode | `REQUEST_SAME_ROLE` | BAD_REQUEST | CONFLICT |
| FileExceptionCode | `REQUIRED_DDB_CLIENT` | BAD_REQUEST | INTERNAL_SERVER_ERROR |
| FileExceptionCode | `REQUIRED_TABLE` | BAD_REQUEST | INTERNAL_SERVER_ERROR |
| OrderExceptionCode | `NOT_MATCH_ORDERED_SUB` | BAD_REQUEST | FORBIDDEN |
| OrderExceptionCode | `ORDER_IS_NOT_ON_SALE` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `ALLOWED_PRODUCT_STATUS_COMPLETED` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `STOCK_LOCK` | BAD_REQUEST | INTERNAL_SERVER_ERROR |
| OrderExceptionCode | `UNCOMPLETED_STATUS` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `SAME_REQUEST_FLAG` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `NOT_ALLOWED_OVERWRITE` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `NOT_CANCELLABLE_STATUS` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `NOT_ALLOWED_TO_UPDATE_ORDER` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `ALREADY_DONE_OR_PROCESSING` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `NOT_MATCH_IDEMPOTENCY_KEY` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `STATUS_IS_NOT_PREPARE` | FORBIDDEN | CONFLICT |
| OrderExceptionCode | `NOT_ALLOWED_TO_REFUND_STATUS` | FORBIDDEN | CONFLICT |
| OrderExceptionCode | `NOT_MATCH_STATUS` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `ALREADY_DELETE_OR_RESTORE` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `NOT_ALLOWED_TO_UPDATE_DELETED_ORDER` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `LINE_ITEM_CHANGED` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `BURST_ORDER_LIMIT_EXCEEDED` | BAD_REQUEST | CONFLICT |
| OrderExceptionCode | `OUT_OF_STOCK` | BAD_REQUEST | CONFLICT |
| ReactionExceptionCode | `CREATE_POST_MISMATCH` | FORBIDDEN | BAD_REQUEST |
| ReactionExceptionCode | `CREATE_COMMENT_MISMATCH` | FORBIDDEN | BAD_REQUEST |
| ReactionExceptionCode | `NOT_MATCH_SUB` | UNAUTHORIZED | FORBIDDEN |
| ReactionExceptionCode | `CANCEL_REACTION_MISMATCH` | FORBIDDEN | BAD_REQUEST |
| ReactionExceptionCode | `POST_DELETED_REQUEST_FORBIDDEN` | FORBIDDEN | CONFLICT |
| ProductExceptionCode | `NOT_MATCH_ON_SALE_STATUS` | BAD_REQUEST | CONFLICT |
| ProductExceptionCode | `INSUFFICIENT_STOCK` | BAD_REQUEST | CONFLICT |
| ProductExceptionCode | `DUPLICATE_NAME` | BAD_REQUEST | CONFLICT |
| ProductExceptionCode | `NOT_ALLOW_UPDATE_STATUS` | BAD_REQUEST | CONFLICT |
| ProductExceptionCode | `PRODUCT_IS_NOT_DELETED` | BAD_REQUEST | CONFLICT |
| ProductExceptionCode | `PRODUCT_IS_DELETED` | BAD_REQUEST | CONFLICT |
| ProductExceptionCode | `PRODUCT_DELETE_TOO_FAST` | BAD_REQUEST | CONFLICT |
| ProductExceptionCode | `PRODUCT_SOFT_DELETE_NOT_ALLOWED_STATUS` | BAD_REQUEST | CONFLICT |
| ProductExceptionCode | `PRODUCT_RESTORE_NOT_ALLOWED_STATUS` | BAD_REQUEST | CONFLICT |
| ProductExceptionCode | `PRODUCT_RESTORE_PREVIOUS_STATUS_INVALID` | BAD_REQUEST | CONFLICT |
| PromotionExceptionCode | `IS_NOT_COMPLETED_STATUS` | BAD_REQUEST | CONFLICT |
| PromotionExceptionCode | `CAN_NOT_HARD_DELETE_DATE` | BAD_REQUEST | CONFLICT |
| PromotionExceptionCode | `IS_NOT_DISPLAY_STATUS` | BAD_REQUEST | CONFLICT |
| PromotionExceptionCode | `CAN_NOT_UPDATE` | BAD_REQUEST | CONFLICT |
| PostExceptionCode | `CAN_NOT_RESTORE` | BAD_REQUEST | CONFLICT |
| PostExceptionCode | `ALREADY_DELETE` | BAD_REQUEST | CONFLICT |
| GlobalExceptionCode | `FAIL_PUBLISH_SQS` | 400 | 502 |
| GlobalExceptionCode | `SQS_JSON_PARSE_ERROR` | 400 | 500 |
| ChatExceptionCode | `INVALID_METADATA` | BAD_REQUEST | INTERNAL_SERVER_ERROR |

## 안내문 반영과 제외

shopping-guide.txt에는 사용자 입력 조건·소유권·상태별 제한과 오류 시 조치를 반영한다. DynamoDB 테이블명·클라이언트 주입·키 암호화·Outbox 메시지 상세는 사용자용 지식으로 추가하지 않는다. 서버 오류를 입력 오류로 안내하지 않는다.

## 프론트엔드 및 코드 간 불일치

- 주간 프로모션: 화면 안내의 시작·종료 경계가 서버의 주간 등록·기간 검증 기준과 달랐다. 안내문은 서버가 정의한 주의 시작과 종료 경계에 맞춰 보완했다. 프론트 구현은 이번 범위에서 수정하지 않았다.
- 프로모션 수정·삭제: 일반 가이드보다 서버의 허용 상태 집합이 넓다. PromotionStatus 및 실제 정책을 기준으로 안내문을 보완했다.
- 프로모션 영구 정리: ExceptionCode 메시지의 1년과 정리 정책의 180일이 다르며 내부 정리 작업이다. 고객의 환불·개인정보 보관 정책으로 전재하지 않았다.
- 상품 복원: 상태 enum의 검사 조건과 반환 가능한 상태 집합에 불일치가 있어 사용자에게 복원 성공을 보장하지 않는다. 이번에는 상태 전이 로직을 변경하지 않았다.
- 상품 일반 수정 정책에 SELLER / ROLE_SELLER 표기와 허용 판정이 혼재한다. 역할 판정 로직은 이번 범위에서 변경하지 않고 고객 안내는 작업 권한과 현재 상태 확인으로 제한했다.
- ORDER-045가 서로 다른 예외 항목에서 중복 사용된다. 기존 API 호환에 영향을 주는 재번호 부여는 하지 않았다. HTTP 상태와 오류 코드는 별도 문제로 기록했다.
- 이모지·밈모지 서버 환불 정책과 프론트의 환불 API 미연결 화면을 구분했다.

## 도메인별 검토 범위

| 도메인 | 대상 파일 수 |
| --- | --- |
| cart | 6 |
| chatbot | 1 |
| comment | 24 |
| commerce-catalog | 5 |
| commerce-catalog-outbox | 1 |
| emoji | 16 |
| file | 1 |
| inventory | 1 |
| meme | 1 |
| meme-emoji | 25 |
| notification | 1 |
| order | 13 |
| payment | 3 |
| post | 12 |
| product | 15 |
| promotion | 23 |
| reaction | 10 |
| reservation | 1 |
| session | 1 |
| user | 3 |

관련 상수 파일은 각 도메인의 domain/*/src/main/java 아래 *ExceptionCode.java이며 정책은 app/*/src/main/java의 policy/policies 및 *Policy/*Policies 클래스다. 추가로 app의 Rule/Validator/Guard/Assert 이름을 점검했으며 별도 파일은 없었다.


## Handler 일관성 및 큐 회귀 검증

- HTTP Handler는 BusinessException과 플랫폼 CustomException을 공통 ApiErrorResponses.from으로 렌더링하여 선언된 상태코드를 보존한다.
- 잘못된 JSON·입력은 400, 예상하지 못한 내부 오류는 안전한 메시지의 500으로 구분한다.
- 상태 오류를 409로 바로잡은 후 주문 큐의 기존 `status == 409` 재시도 조건도 점검했다. 재고 부족·상품 정보 변경·사용자별 구매 한도 초과는 재시도로 해결되지 않는 확정 업무 실패이므로 OrderQueueRetryPolicy에서 실제 처리 충돌·서버 오류와 구분한다.
- 관련 Handler 규칙과 검사 방법은 `docs/handler-conventions.md`, `scripts/verify-handler-conventions.ps1`에 기록했다.
