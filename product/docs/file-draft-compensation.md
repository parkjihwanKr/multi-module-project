# FileOutbox 상품 초안 실패 보상

파일 업로드를 통해 상품 초안을 만드는 흐름이 최종 실패하면 그 흐름이 남긴 S3 객체, 옵션 재고, 상품 행 및 파일 메타데이터를 정리한다. 상품 생성 재시도는 기존처럼 최대 다섯 번이며, 각 실패 때 즉시 전체 데이터를 삭제하지 않는다.

## 처리 순서

1. FileOutbox 상품 생성 소비자는 실제 저장된 workflowPayload를 읽는다. 상품 및 옵션 재고 저장 시 `sourceOutboxId`를 기록한다. Catalog 생성 Outbox ID도 `PRODUCT_DRAFT#<sourceOutboxId>`로 고정한다.
2. 다섯 번째 실패에서는 원본 Outbox의 TERMINAL_FAILED 전환과 `PRODUCT_CLEANUP#<sourceOutboxId>` 보상 Outbox 저장을 한 트랜잭션으로 수행한다. 보상 이벤트 유형은 PRODUCT_DRAFT_CLEANUP이고 원본 payload, 예상 S3 키, 파일 삭제 키를 보존한다.
3. FileEventApplicationServiceImplV1은 보상 Outbox를 점유하고 ProductCommandOutboundPortV1로 상품 초안을 삭제한다. Product infra는 생성 Outbox ID, REVIEW_PENDING 상태와 버전을 확인한다. 상품 행·이름 예약·상품 집계 감소·Catalog 생성 Outbox 삭제는 한 트랜잭션이다. 상품이 이미 없어졌다면 집계를 다시 감소시키지 않는다. 다른 생성 흐름의 상품 또는 생성 ID가 없는 기존 상품이면 참조하는 파일 키를 반환해 뒤따르는 S3 및 File 행 삭제에서 제외한다.
4. InventoryCommandOutboundPortV1로 해당 productId의 재고를 정리한다. 모든 Scan 페이지를 처리하며 `baseProductId`와 `sourceOutboxId`가 모두 일치하는 행만 찾는다. 각 삭제 시에도 생성 ID가 일치하고 reservedQty=0인지 조건부 확인한다. 옵션 개수 제한은 없다.
5. S3ObjectStorage가 실제 S3Client.deleteObject를 호출해 원본 Outbox가 가진 public/private 객체를 삭제한다. 이어서 FileRepository가 `(userSub, productDraftFileId(objectKey))` 행을 BatchWrite로 삭제한다. 미처리 항목은 기존 Repository 재시도 후 여전히 남으면 실패를 전파한다.
6. 모든 작업이 완료된 뒤 보상 Outbox를 DONE으로 바꾼다. 중간 실패는 FAILED로 기록하고 예외를 전파한다. 다음 처리에서는 이미 삭제된 상품·재고·S3 객체·파일 행을 다시 정리해도 안전하게 진행한다.

S3와 여러 DynamoDB 테이블의 삭제를 하나의 트랜잭션으로 묶을 수 없으므로, 보상 Outbox가 완료 여부를 관리한다. 상품을 먼저 삭제해 정리 중 새 승인 흐름이 해당 초안을 사용하지 못하게 한다.

## 소유권과 재처리 기준

- 다른 생성 Outbox ID의 상품·재고는 삭제하지 않는다. 재고 생성 재시도도 생성 ID가 다른 동일 옵션을 기존 성공으로 취급하지 않는다.
- 이미 승인된 동일 생성 상품의 삭제는 실패한다. 그 경우 뒤따르는 재고·이미지 삭제도 실행하지 않는다. 예약된 재고의 삭제도 거절한다.
- malformed 원본 payload가 상품 생성에 도달하지 못한 경우에는 상품 ID를 추정하지 않고 예상 업로드 파일만 정리한다. SQS 메시지에 들어온 별도 productId를 삭제 대상으로 사용하지 않는다.
- 생성 ID가 없는 기존 상품·재고는 소유권을 추정해 삭제하지 않는다. 이전 TERMINAL_FAILED 데이터에 대한 소급 실행 및 실제 AWS 리소스 삭제는 이번 코드 수정에서 실행하지 않았다.
- PROCESSING 상태는 processingAt 기준 120초 후 재점유할 수 있다. 현재 FileOutbox 소비 Lambda의 60초 실행 제한과 SQS의 180초 visibility timeout에 맞춘 값이다.
- 보상 처리 자체가 다섯 번 실패해도 코드에서 TERMINAL_FAILED로 버리지 않는다. 현재 SQS maxReceiveCount=5 설정에 따라 DLQ에 도달하면 redrive해야 한다. 저장된 FAILED 보상은 재처리할 수 있다.
- 상품 트랜잭션은 생성 Catalog Outbox를 제거한다. 이미 Catalog에 반영된 projection 행을 물리 삭제하는 별도 작업은 이 보상의 네 가지 삭제 대상에 포함하지 않는다.

## 검증

추가 테스트 27개와 기존 회귀 테스트 121개, 총 148개가 통과했다. 전체 compileJava 통과. AWS SDK는 모킹했고 AWS 배포 및 실제 데이터 삭제는 하지 않았다.

| 테스트 | 검증 내용 |
|---|---|
| ProductDraftCleanupWorkflowTest | 삭제 순서, 재고·파일 정리 실패 후 재시도, 중복 완료 메시지, 잘못된 payload 파일 정리, 승인된 상품의 파일 보호 |
| ProductDraftFileCleanupTest | 실제 S3Client 삭제 요청 및 File 테이블 행 삭제, S3 실패 전파, 파일 미처리 항목 재시도, 최종 실패 보상 생성, 보상 실패 상태 유지 |
| ProductCleanupOutboxTransactionTest | 원본 실패·보상 생성의 원자성, 조건부 중복 처리, 인프라 오류 전파, 120초 재점유 |
| InventoryFailedDraftCleanupTest | 빈 페이지를 포함한 전체 재고 페이지 처리, 복합 PK 삭제, 생성 흐름 소유권과 예약 수량 조건, 중복 정리 |
| ProductFailedDraftCleanupTest | 상품·이름 예약·집계·생성 이벤트 삭제, 재정리 시 집계 보존, 기존 상품·승인 상품 보호 |

최종 실행 로그: 루트 `orphan-compensation-final.log`.
