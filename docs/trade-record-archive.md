# 주문·결제·프로모션 아카이브

## 보존 정책

[전자상거래법 제6조](https://law.go.kr/lsLinkCommonInfo.do?lsJoLnkSeq=1021872397)와 [시행령 제6조](https://www.law.go.kr/lsLinkCommonInfo.do?lsJoLnkSeq=1018638379)는 계약·청약철회 및 대금결제·공급 기록을 5년, 표시·광고를 6개월, 불만·분쟁 처리 기록을 3년 보존하도록 규정한다. 법은 거래당사자의 열람·저장 방법도 요구한다. 법에 따라 계속 보존하는 개인정보는 분리 보관·관리한다. [개인정보 보호법 제21조](https://www.law.go.kr/LSW/lsLawLinkInfo.do?chrClsCd=010202&lsId=011357&lsJoLnkSeq=900078908)

워커는 적용할 기록 유형을 정하고, 서비스 운영 정책으로 종료·결제·환불·수정 시각 중 레코드에서 확인 가능한 가장 최근 시각을 기준으로 보존 정책에 지정된 달력상의 기간을 계산한다.

| 원본 | 대상 상태 | 이동 기준 |
| --- | --- | --- |
| Orders | `CONFIRMED`, `CANCELLED`, `REFUNDED`, `REJECTED` | 5년 |
| Payments | `SUCCEEDED`, `REFUNDED`, `CANCELED` | 5년, 진행 중이거나 재시도 가능한 환불 제외 |
| Promotions | `DELETED`이고 `deletedAt`이 있는 행 | 기본 5년. 운영자가 `archiveRecordType=ADVERTISING_ONLY`로 확인했고 수수료가 0이며 거래 참조가 없는 행은 6개월 |

`archiveHold=true`인 행은 보존한다. 불만·분쟁 레코드 자체는 이 작업 범위에 포함하지 않는다. 결제 이동은 연결된 주문의 종료 조건 또는 이전 이동 기록을 확인한다. 주문도 연결된 결제가 진행 중이면 이동을 보류한다. 소비자 열람 처리, 분리 보관 정책, S3 최종 파기 기한은 운영에서 검토하고 적용한다. 이 템플릿에는 S3 영구 삭제나 만료 정책이 없다.

## 배포와 확인

1. 실제 원본 테이블을 보유한 Order·Payment 템플릿을 배포한다. 추가된 `ArchiveStatusUpdatedAtIndex`가 각 테이블에서 `ACTIVE`인지 확인한다. Promotion은 기존 `UpdatedAtIndex`를 사용한다. Promotion의 기존 정리 Lambda도 새 아티팩트로 갱신해야 이전의 직접 물리 삭제가 중단된다.
2. 별도 스택에 `infra/cfn/trade-record-archive/trade-record-archive.yml`을 배포한다. 아티팩트 ZIP 루트에는 `infra/runtime/trade-record-archive`의 `worker.py`와 `policy.py`가 있어야 한다. 원본 세 테이블 이름과 아티팩트 S3 버킷·키를 전달한다. 스택을 실행하는 배포 역할에는 이 스택의 S3·DynamoDB·Lambda·Scheduler·IAM 리소스 생성 권한이 필요하다.
3. 초기 `ArchiveMode=COPY`, `EnableSchedule=false`에서 테스트한다. 수동 호출로 아카이브 객체와 카탈로그를 확인한다. 실제 이관은 조회·정산·환불에서 사라진 원본을 어떻게 처리할지 확인한 뒤 `ArchiveMode=MOVE`와 `EnableSchedule=true`를 적용한다. 스케줄러는 15분마다 인덱스를 조회하고 페이지 위치를 이어서 처리한다.

```powershell
New-Item -ItemType Directory -Path build -Force | Out-Null
Compress-Archive -Path @(
    '.\infra\runtime\trade-record-archive\worker.py',
    '.\infra\runtime\trade-record-archive\policy.py'
) -DestinationPath '.\build\trade-record-archive.zip' -Force
```

워커는 같은 스냅샷을 같은 S3 키에 조건부 저장하고 읽어서 확인한다. `MOVE`에서는 원본이 조회 시점과 같은 상태인지 조건으로 검사한 뒤 DynamoDB 트랜잭션으로 카탈로그 기록과 원본 삭제를 함께 처리한다. 즉시 복원이 필요한 경우 먼저 조회 도구로 아카이브의 체크섬을 검증한다. 조회 도구에는 카탈로그의 `GetItem`과 아카이브 객체의 `GetObject` 권한이 필요하다.

```powershell
python .\infra\runtime\trade-record-archive\read_archive.py `
  --profile '<archive-reader-profile>' --source-table 'memeowhub-orders-dev' `
  --id '<order-id>' --catalog 'memeowhub-trade-archive-catalog-dev' `
  --bucket '<ArchiveBucketName>' --output '<private-directory>\order-archive.json'
```
