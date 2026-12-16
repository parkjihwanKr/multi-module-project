# 제외한 이모지 주문 부하 자료 재비교

## 자료의 용도

`scripts/burst-emoji-item/discarded/`의 과거 JSON을 재검산한 기록이다. 새 관측 스키마의 결과나 소비자 SnapStart 변경 후 성능을 나타내지 않는다. 원본 JSON은 수정하지 않았다.

20ms 간격으로 요청을 시작하는 방식 자체는 고정 도착률 50 RPS 모델에 맞는다. 그러나 과거 실행에서는 실제 발송이 늦었고, 주문 완료 시각을 연속 관측하지 않아 50 RPS 처리 한계나 전체 완료 시간을 증명하지 못한다.

## 결과 비교

| 항목 | 1 API | 10 API | 50 API |
| --- | ---: | ---: | ---: |
| 목표 요청 속도 | 1건/초 | 10건/초 | 50건/초 |
| 발송 / HTTP 202 접수 수 | 1 / 1 | 10 / 10 | 50 / 50 |
| 첫 1초 안의 요청 시작 수 | 1 | 10 | 33 |
| 다음 1초 구간의 요청 시작 수 | 0 | 0 | 17 |
| 원본 보고 RPS | 1 | 10 | 25 |
| 원본 집계 발송 구간 | 1초 | 1초 | 2초 |
| 전체 접수 응답 회수 시간 | 4.969초 | 5.703초 | 4.116초 |
| 관측 응답 P50 | 4,930.752ms | 3,332.092ms | 3,030.409ms |
| 관측 응답 P95 | 4,930.752ms | 5,588.179ms | 3,387.993ms |
| 최대 발송 지연 | 3.079ms | 75.575ms | 562.514ms |
| Accepted 이후 주문 생성 확인 시간 | 미측정 | 미측정 | 미측정 |
| 첫 요청부터 전체 성공·실패 관측 시간 | 미측정 | 미측정 | 미측정 |
| 후속 조회에서 ID·멱등성 키가 일치한 주문 수 | 1 | 10 | 15 |
| 후속 조회 시 QUEUED | 0 | 0 | 35 |

## 재검산과 해석

요청 수·고유 멱등성 키 수·202 접수 수는 각각 1·10·50으로 일치한다. 요청별 지연으로 재계산한 P50/P95와 최대 발송 지연도 원본 summary와 일치한다.

50 API는 첫 1초 안에 33건, 다음 구간에 17건을 시작했다. 첫 요청부터 마지막까지 약 1.541초가 걸렸고 평균 시작 간격은 약 31.454ms다. 따라서 정확한 50 RPS 입력 조건으로 보지 않는다.

원본 sendWindowSeconds에는 정수 오버로드 선택으로 소수 구간이 반올림되는 집계 오류가 있었다. 따라서 원본의 25 RPS도 정밀한 실제 발송률로 해석하지 않는다. 발송 offset에서 계산한 `(마지막 offset + 목표 간격)` 기준 평균은 약 32건/초이며, 이것도 서버 도착률의 직접 측정값은 아니다.

50 API의 P50/P95가 10 API보다 낮더라도 동일 부하에서 서버 처리 능력이 개선됐다고 해석할 수 없다. 실제 부하가 다르고 각 조건을 단 1회 실행했으며, 1 API는 표본이 하나여서 P50/P95가 동일하다.

## 주문 저장 확인 기록

`existing-orders-verification.json`은 기존 요청의 상태와 주문 정보를 GET으로 확인한 읽기 전용 기록이다. DynamoDB 직접 GetItem/BatchGetItem은 IAM 권한으로 거부되어 기존 구매자의 인증된 API 경로로 확인했다. 새 주문이나 취소 요청은 보내지 않았다.

1 API는 1건, 10 API는 10건, 50 API는 15건에서 주문 ID와 멱등성 키 일치를 확인했다. 확인된 26개 주문은 모두 수량 1·총액 100이다. 조회 당시 1 API의 1건과 10 API의 8건은 CANCELLED였고, 10 API의 2건과 50 API의 15건은 PAYMENT_PENDING이었다. CANCELLED는 행이 저장되지 않았다는 뜻이 아니며 취소 원인은 조사하지 않았다.

50 API의 나머지 35건은 당시 QUEUED이며 예상 주문 ID GET이 404였다. 이는 조회 시점의 상태이지 최종 실패 판정이나 현재 상태가 아니다. 최초 상태 조회의 일부 500은 재조회했으며, 최종 35건의 주문 GET 404를 업무 실패로 집계하지 않는다.

기존 자료에는 Accepted 이후 주문 생성 확인까지의 지연과 첫 요청부터 마지막 성공·실패까지의 연속 관측값이 없다. 후속 조회 시각으로 과거 완료 시간을 역산하지 않는다. 두 지표는 새 스크립트로 다시 측정한다.

## 소비자 시작 방식 변경과 비교 조건

수정 전 order.yml 소스에서는 소비자가 별칭 없는 함수 참조로 연결됐고 소비자 함수에 SnapStart 설정이 없었다. 이번 변경은 소비자 SnapStart 활성화, 게시 버전 생성, live 별칭 생성, SQS 매핑의 live 별칭 호출이다. 과거의 실제 배포 상태와 Init/Restore 로그는 discarded 자료만으로 확인할 수 없다. 따라서 기존 결과를 Init 콜드 스타트 기준으로 확정하거나 SnapStart 적용 후 결과로 취급하지 않는다.

`EmojiItemOrderConsumerMaxConcurrency`는 Provisioned Concurrency가 아니라 SQS 소비 상한이다. order.yml에는 제거할 ProvisionedConcurrencyConfig가 없었다. 이 상한의 기본값 10은 유지하며 소비자 시작 방식만 SnapStart로 바꿨다. 두 옵션은 대체 관계가 아니다.

현재 전송 코드는 `targetType + ":" + emojiItemId`를 FIFO messageGroupId로 사용한다. 이번 입력은 같은 이모지이므로 동일 그룹이다. 같은 그룹은 순차 처리되므로 소비 상한 10이 이 그룹의 병렬 소비자 10개를 뜻하지 않는다. 단일 이모지 집중 부하와 여러 이모지 그룹 부하는 별도 시나리오로 구분해야 한다. 이번 변경에서 그룹 구성·배치 크기·소비 상한은 바꾸지 않았다. [AWS FIFO 동시성 설명](https://docs.aws.amazon.com/lambda/latest/dg/services-sqs-scaling.html)

## 원본 파일

- [1 API 원본](../../scripts/burst-emoji-item/discarded/emoji-item-1rps-20261031T065105479Z.json)
- [10 API 원본](../../scripts/burst-emoji-item/discarded/emoji-item-10rps-20261031T070350553Z.json)
- [50 API 원본](../../scripts/burst-emoji-item/discarded/emoji-item-50rps-20261031T071746769Z.json)
- [후속 주문 조회 기록](../../scripts/burst-emoji-item/discarded/existing-orders-verification.json)

프론트엔드 도메인 호출 결과 `emoji-item-1rps-20261031T064457616Z.json`과 예시 도메인 호출 결과 `emoji-item-1rps-20261031T064641746Z.json`은 정상 API 성능 비교에서 제외한다.

새 측정은 [관측 기준 문서](burst-emoji-item-order-comparison.md)를 따른다.
