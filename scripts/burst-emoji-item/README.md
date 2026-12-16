# 이모지 아이템 주문 폭주 비교 실행

General 기본 실행은 V2의 `POST /prepare`에서 `PrepareOrderLineHandler`를 호출해 1·10·50 RPS를 각각 1초 동안 테스트한다. HTTP 200 응답의 주문 ID로 V1 주문 상세를 조회한다.

폭주 비교는 General에서 `--order-path burst`를 명시한다. General 폭주 경로를 테스트하려면 Order를 `deploy-order.ps1 -Burst`로 배포한 환경의 주소를 지정한다. General 폭주·Cost Optimizer·Best Practice는 기본으로 1 → 10 → 50 → 100 → 200건을 각 1회 발송한다. 처음 네 시나리오는 1초, 마지막은 100 RPS로 2초간 실행한다. `--rates`로 선택한 1초 시나리오만 실행하거나 `--samples`로 반복 횟수를 변경할 수 있다.

기본 실행에는 General 일반 경로 61명, General 폭주 경로와 Best Practice 각각 361명의 서로 다른 구매자가 필요하다. Cost Optimizer는 기본 fixture에서 161명, `--actors-v2`의 별도 fixture에서 200명을 사용한다. [Best Practice 전용 5초 실행](../burst-best-practice-emoji-item/README.md)

각 부하 직전에 멈춘다. 테스트 대상을 확인한 뒤 Enter를 누른다. 폭주 경로에서는 이전 회차의 테스트 메시지와 큐·DLQ도 확인한다. 발송 목표 미달이나 5분 내 미확인이 발생하면 결과를 저장하고 다음 표본을 실행한다. 불완전한 결과나 FIFO 매핑 변경이 감지되면 실행을 중단한다.

저장소 루트에서 네트워크 없이 발송 계획을 확인할 수 있다.

```powershell
python scripts/burst-emoji-item/run-load-comparison.py --preview
```

실행기는 대응하는 매니페스트가 있으면 세션 만료 시각을 확인한 뒤 요청을 보낸다. v3가 만료된 경우 새 suffix로 fixture를 만든 뒤 등록하고, `--actors`로 새 파일을 지정한다. 새 비교를 시작할 때는 이전에 같은 아이템을 주문한 구매자를 재사용하지 않는다. 구성별로 새 fixture를 만들거나, 더 큰 fixture에서 중복되지 않는 `--actor-offset` 구간을 지정한다.

```powershell
python scripts/burst-cost-optimizer-emoji-item/mock-buyers.py generate --suffix general-v4 --count 61
python scripts/burst-cost-optimizer-emoji-item/mock-buyers.py insert --suffix general-v4
```

`generate`는 로컬 파일만 만든다. 실제 주문을 실행하려면 테스트 환경에 해당 사용자와 세션이 먼저 등록돼 있어야 한다. 기존 도구의 `insert`는 dev DynamoDB에 쓰는 별도 작업이다. fixture 디렉토리에는 세션 쿠키가 있으므로 Git에서 제외한다. [fixture 등록 절차](../burst-cost-optimizer-emoji-item/README.md)

```powershell
python scripts/burst-emoji-item/run-load-comparison.py --mode general `
  --api $env:ORDER_API_BASE_URL --read-api $env:ORDER_READ_API_BASE_URL `
  --actors scripts/mock-data/actors-dev-general-v4.json `
  --item 31b48cbf-6499-46b1-b0b4-b6129ea98b66 --unit-price 10 --rates 1 10 50 `
  --output-directory "$env:USERPROFILE/Documents/memeowhub-order-benchmarks"
```

비교 조건은 구매자별 POST 한 번, 전체 GET 초당 최대 20회다. 최초 POST부터 300초 이내에 일반 경로는 유효한 HTTP 200, 폭주 경로는 유효한 HTTP 202가 확인돼야 한다. 두 경로 모두 주문 상세의 주문 ID·멱등성 키 일치와 각 초의 발송 목표를 확인한다. 실행 보고서의 `intakePath`는 실제 POST 경로다.

원본은 `<mode>-<rate>-sample-<nn>-v2.json`, 집계는 `comparison-v2.json`이다. `byRate.roundAverages`에는 라운드별 건수·지연 평균과 지연 집계에 포함된 라운드 수를 기록한다. `byRate`의 지연 분포는 해당 부하의 전체 요청을 합쳐 집계한다. 종료 코드 0은 전 표본 통과, 1은 발송 또는 완료 조건 미달, 2는 실행·FIFO 검증·요청한 계측 오류를 뜻한다. [과거 실측 집계 v1](../../order/docs/burst-emoji-item-order-optimizer-comparison-v1.json) · [과거 합성 비교 v1](../../order/docs/burst-emoji-item-order-ten-sample-comparison-v1.json)

