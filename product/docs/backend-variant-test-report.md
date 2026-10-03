# 상품 옵션·재고 백엔드 검증 결과

검증일: 2026-10-02. 후속 보상 변경까지 포함해 요청 범위 21개 모듈의 40개 테스트 클래스, **148개 테스트 통과**(실패·오류·건너뜀 0). 전체 `compileJava`와 최종 Gradle 실행은 `BUILD SUCCESSFUL`이다. 기존 121개 회귀 테스트와 이번 보상 테스트 27개를 합산했다.

AWS SDK를 모킹하고 실제 Handler, ApplicationService, Converter 및 저장 Adapter가 만드는 요청을 검증했다. 실제 AWS DynamoDB/S3/SQS 배포 환경에서 실행한 결과는 아니다. 프론트엔드 이미지 가공·표시 검증은 이번 백엔드 테스트 범위에 포함하지 않았다.

## 요청별 확인 결과

| 요청 | 확인한 동작 | 주요 테스트 |
|---|---|---|
| 1. 동기 업로드 | 실제 `UploadsPresignHandler`의 인증, 입력 검증, URL 발급, 업로드 intent 응답 및 Outbox 요청. 인증 누락 403, 파일 크기 오류 400, URL 발급 실패 500 시 Outbox 미생성 | ProductUploadWorkflowIntegrationTest |
| 2. 옵션별 재고 | `consumeFileOutbox`에서 옵션별 수량 저장. PK **속성명은 `productId`**, 값은 `ProductId#ProductColor#ProductSize`. 최초 reservedQty=0, baseProductId 보존. 재처리 시 사용 중인 재고 수량을 덮어쓰지 않음 | ProductUploadWorkflowIntegrationTest, InventoryVariantCreateTest |
| 3. 여러 색상·단일 사이즈 | 여러 색상 + `["M"]` 또는 `"M"` 입력을 동기 변환 → 비동기 상품 생성 → Product DynamoDB List → Catalog Outbox 배열까지 확인 | ProductUploadWorkflowIntegrationTest |
| 4. 여러 사이즈·단일 색상 | 여러 사이즈 + `["BLACK"]` 또는 `"BLACK"`도 같은 흐름으로 확인. 단일 문자열 옵션은 한 원소 리스트로 정규화 | ProductUploadWorkflowIntegrationTest |
| 5. 실패 보상 | 최종 실패와 보상 이벤트의 원자적 저장, 생성 흐름별 상품·재고 삭제, 실제 S3Client 삭제 요청과 File 행 삭제, 부분 실패 후 재시도, 기존 상품 보호 | ProductDraftFailureStagesTest, ProductDraftCleanupWorkflowTest, ProductDraftFileCleanupTest, ProductCleanupOutboxTransactionTest, ProductFailedDraftCleanupTest, InventoryFailedDraftCleanupTest |
| 6. InventoryOutbox | 재고 Stream 변경 감지, 조건부 Outbox 생성, PENDING 발행, 중복 방지, 소비 실패·재시도, 120초 처리 lease 회수 | InventoryStockStreamConverterTest, InventoryStockStreamOutboxTest, InventoryStockOutboxConsumerTest, InventoryStockOutboxLeaseTest |
| 7. 이전 변경 회귀 | 옵션별 예약·차감·만료·취소·환불, 중복 환불 방지, 품절 주문 거절, 응답 List 직렬화, 상품·Catalog 상태 전이와 역순 이벤트 방어 | OrderLineTxnRepositoryTest, PrepareOrderLineApplicationServiceTest, OrderExpiryReconciliationTest, ProductOptionContractsTest, OrderOptionResponsesTest, CatalogOptionResponseTest, ProductStockStatusTest, CatalogStockStatusProjectionTest |
| 8. Cognito | `UserAtomicRepositoryImplV1` 생성자에 USER_OUTBOX_TABLE 인자 전달. Cognito wiring 모듈 컴파일 통과 | :user:wiring:cognito-trigger-wiring:compileJava |

FileOutbox 저장 테스트에서는 실제 Repository의 `PutItemRequest`에 옵션 배열 JSON, 예상 파일 키, PRODUCT_DRAFT_CREATE 및 PENDING 상태가 들어가는지 확인했다. 중복 intent는 조건부 저장 실패를 처리하며 기존 Outbox를 업데이트하지 않는다. 메서드명은 `createWaitingForUpload`지만 현재 저장 상태는 PENDING이다.

상품 상태는 옵션 전체 재고를 합산한다. 한 옵션이 비어도 다른 옵션에 availableQty가 있으면 ON_SALE, 전체 availableQty=0이면서 reservedQty>0이면 TEMPORARILY_SOLD_OUT, 둘 다 0이면 SOLD_OUT이다. 예약 해제·환불로 재고가 돌아오면 판매 기간 내 ON_SALE로 복구한다. 임시 품절 Catalog는 공개 ON_SALE 조회 인덱스에 유지하고 실제 상태를 응답한다. 120개 옵션도 제한 없이 계산하며 DynamoDB 트랜잭션 100개 항목 제한을 넘기지 않는지 검증했다.

## 실패와 보상: 후속 수정 반영

1. 동기 presign은 파일을 S3에 직접 저장하지 않는다. URL 발급 실패 시 Outbox를 만들지 않는다. Outbox 생성 실패 시 요청은 실패하며 정상 URL 응답을 반환하지 않는다.
2. 비동기 처리에서는 예상 S3 파일 존재를 확인하고 상품 옵션을 검증한 뒤 파일 메타데이터, 옵션 재고, 상품 생성 순서로 진행한다. 중간 실패는 FAILED로 기록하고 다시 처리한다.
3. 상품 생성의 다섯 번째 실패에서 원본 TERMINAL_FAILED 전환과 PRODUCT_DRAFT_CLEANUP Outbox 생성을 한 DynamoDB 트랜잭션으로 저장한다.
4. 보상 ApplicationService는 해당 생성 Outbox ID가 기록된 검수 대기 상품, 이름 예약, 상품 집계, Catalog 생성 Outbox를 트랜잭션으로 정리한다. 이어서 해당 productId와 생성 Outbox ID가 일치하는 옵션 재고를 모두 정리하고, S3 객체 및 File 행을 삭제한 뒤 보상을 완료한다.
5. 상품 저장 후 완료 처리만 실패한 경우에도 상품 행을 먼저 정리한다. 이미 승인된 상품은 보상 삭제를 거절하며 그 상품의 파일·재고 정리도 중단한다. 다른 생성 흐름의 기존 상품·재고는 삭제 대상으로 추정하지 않는다. 기존 상품이 참조하는 이미지·썸네일·증빙 키는 S3 및 File 행 삭제에서 제외한다.
6. 보상 실패는 FAILED로 유지해 재처리할 수 있다. 같은 상품을 다시 정리해도 상품 집계가 중복 감소하지 않는다. FileOutbox PROCESSING은 120초 경과 후 재점유 가능하다.
7. 실제 S3Client/DynamoDB 요청을 모킹해 삭제 대상과 실패 전파를 검증했다. 실제 Lambda 강제 종료나 AWS 장애를 발생시키지는 않았다. SQS DLQ에 도달한 메시지의 재처리는 redrive가 필요하다.

자세한 소유권 기준, 실행 순서 및 운영 범위는 `file-draft-compensation.md`를 참고한다.

## 실행 증거와 전체 컴파일

- 최종 전체 컴파일·선택 모듈 실행 로그: 루트 `orphan-compensation-final.log`.
- 모듈별 XML/HTML 결과: 각 모듈 `build/test-results/test/`, `build/reports/tests/test/`.
- `UserEventApplicationServiceImplV1`의 존재하지 않는 인터페이스 참조와 다른 app 모듈 import를 제거하고 자체 Stream port로 발행을 위임하는 구현으로 수정했다. 해당 port 의존성을 명시했으며 **전체 백엔드 compileJava가 통과했다.**
- File CloudFormation의 Outbox 트랜잭션, 재고 Scan 및 상품·재고 삭제 IAM 권한을 반영했다. YAML 구문 검사 통과. AWS 배포는 실행하지 않았다.

최종 실행 대상은 file의 adapters/file-app/file-event-app/file-event-infra/file-outbox-infra, inventory의 stream adapter/export/stream/consumer infra, product의 contract/product-ddb/export infra, commerce-catalog의 port/consumer infra, order의 prepare adapter/prepare·consumer·refund app/contract/ddb·refund infra 및 Cognito wiring 컴파일이다.
