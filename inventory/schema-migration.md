# Inventory 테이블 전환

새 테이블 이름은 `memeowhub-inventory-{env}`, PK는 `id`이다.

| 의미 | 기존 필드 | 새 필드 |
| --- | --- | --- |
| 옵션 재고 ID (`상품ID#색상#사이즈`) | productId | id |
| 원본 상품 ID | baseProductId | productId |

수량, 예약 수량, version, 초기 수량, sourceOutboxId 등 다른 값은 유지한다.
기존 Java port/domain의 getProductId가 재고 ID를 뜻하는 계약은 이번에 유지한다.
DynamoDB 매퍼는 이 값을 id로 읽고 저장한다. CreateInventoryCommand의 productId는 원본 상품 ID다.
예약 테이블과 Outbox payload의 productId도 기존 옵션 재고 ID 계약을 유지한다.
재고 Stream 입력에서만 id를 읽어 동일한 재고 이벤트를 만든다.

테이블 이름 변경은 CFN에서 테이블 교체를 유발한다.
`infra/cfn/inventory/inventory.yml`의 기존 물리 테이블은 UpdateReplacePolicy/DeletionPolicy Retain으로 보존한다.
새 테이블이 생성되어도 데이터는 자동 복사되지 않는다.
참고: [AWS CFN DynamoDB TableName](https://docs.aws.amazon.com/AWSCloudFormation/latest/TemplateReference/aws-resource-dynamodb-table.html#cfn-dynamodb-table-tablename).

기존 데이터가 있다면 전환 시 다음 순서를 적용한다.

1. 주문·결제·재고 쓰기를 멈추고 진행 중인 큐/Stream 처리를 정리한다. 예약 수량도 이전해야 한다.
2. 기존 테이블 전체 데이터를 백업하고, 새 테이블과 Lambda/Stream 연결 변경을 준비한다.
3. Scan JSON의 모든 페이지를 확보하고 `scripts/convert-inventory-schema.py`로 필드를 변환한다.
   이 도구는 로컬 JSON만 만들고 AWS에는 쓰지 않는다.
4. 검토한 데이터를 새 테이블에 복사한 뒤 행 수, id/productId, 수량·예약·ver를 검증한다.
   데이터 복사 시 새 Stream 이벤트가 발생할 수 있으므로 Consumer 실행 재개 시점을 조정한다.
5. Inventory·Product·Order·Payment·File의 Lambda 코드, 환경 변수, IAM 정책을 함께 갱신한다.
   workflow/CFN의 기존 명시 파라미터 값도 새 이름으로 재지정해야 한다.
6. 재고 생성·주문 예약·예약 해제·소비·환불 및 상품 상태 동기화를 확인한 뒤 쓰기를 재개한다.

```powershell
python scripts/convert-inventory-schema.py inventory-old-scan.json inventory-new-items.json
python -m unittest discover -s scripts/tests -p "test_inventory_schema_conversion.py"
```

과거 부하 테스트 JSON은 당시 테이블 이름을 기록한 결과이므로 자동 수정하지 않는다.
새 주문 테스트는 변경된 테이블 이름을 사용한다. 기존 테이블의 실제 삭제와 AWS 배포/복사는 별도 작업이다.
