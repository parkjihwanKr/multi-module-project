# MyPage

1. 거의 모든 영역들을 한 곳에 집계하여 처리하는 페이지
e.g) 나의 장바구니 개수, 나의 주문 요약 현황, 나의 상품 주문 갯수, 나의 댓글 좋아요 수..

## MyPage Aggregate API 처리 방법 고찰
1. GSI Query Count
   * GSI partition key에 request.getSub()를 넣어 Query하고, 매칭 row 수를 count하는 방법
   * GSI Query 자체는 가능하지만, count는 매칭되는 row 수에 비례해 read cost와 pagination 부담이 증가함
   * 장바구니, 리액션처럼 사용자별 row 수가 계속 늘어나는 도메인에서는 MyPage 조회 API에 적합하지 않음
   * QueryRepositoryImplV1 안에서 간단하게 구현 가능하지만, 확장성 측면의 trade-off가 큼

2. Single-Table design
   * 도메인 테이블 안에 집계용 item(row)을 추가 저장하는 방식
   * 예: Cart table 안에 `CART_SUMMARY#<sub>` item을 두고 `totalCount`를 저장
   * 생성/삭제 write 시 원본 item과 summary item을 `TransactWriteItems`로 함께 갱신함
   * 기존 write보다 Put/Delete 1회 + Summary Update 1회가 추가되지만, 조회는 summary item 단건 Get으로 끝남
   * 구현 자체에서 Summary 객체 및 TxnRepositoryImplV1를 추가 구현해야함

3. MyPage Outbox
   * MyPage projection table에 사용자별 집계 결과를 저장하고 sub로 조회하는 방법
   * MyPage DynamoDB 추가 운영 및 다른 도메인의 Outbox, DynamoDB Stream 등 추가 인프라 운영이 필요함
   * 여러 도메인의 projection을 통합 관리할 때는 적합하지만, 단순 count 집계만 위해서는 과하게 보일 수 있음
   * 조회는 단건 Get 중심이라 빠르지만, 실시간 정합성보다 eventual consistency와 운영 복잡도를 함께 고려해야함

| 방식                          |   적합도 | 이유                      |
| --------------------------- | ----: | ----------------------- |
| Query로 매번 count             |    낮음 | row 수 증가에 따라 느려짐        |
| Scan + filter count         | 매우 낮음 | 전체 GSI 읽음               |
| CartSummary 동기 갱신           |    높음 | 정확하고 빠름                 |
| Stream으로 CartSummary 갱신     |    중간 | eventual consistency 발생 |
| Outbox로 CartSummary 갱신      |    낮음 | Cart 내부 집계치에는 과함        |
| Outbox로 MyPage/Analytics 갱신 |    높음 | 다른 모듈 projection이면 적절   |

## MyPage Aggregate API 처리 방법

Single-Table design의 aggregate item 방식으로 처리하기로 함.
1. GSI Query Count는 장바구니, 리액션 등 사용자별 row가 많이 쌓이는 도메인에서 row 수에 비례해 지연과 RCU 비용이 증가함.
2. MyPage Outbox는 Product, Order, Cart 등 많은 도메인에 Outbox / Stream / projection 운영 설계가 필요해 현재 단순 count 집계 요구에는 복잡도가 큼. 또한 eventual consistency를 고려해야함.
3. 따라서 중간 단계로 각 도메인 테이블 안에 Summary item을 두고, 원본 write와 summary count 갱신을 같은 트랜잭션으로 묶는 Single-Table Design을 사용함.
