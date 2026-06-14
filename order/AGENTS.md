# Compensate Logic

## 개요

`multi-module-project`는 멀티 모듈 구조를 사용하기 때문에, 단일 Spring Boot 애플리케이션에서 제공하는 `@Transactional`만으로 모든 도메인 간 데이터 정합성을 보장하기 어렵다.

특히 다음과 같이 여러 도메인 또는 외부 시스템이 함께 동작하는 경우에는 하나의 로컬 트랜잭션으로 처리할 수 없다.

```text
Order
→ Payment
→ Inventory
→ Reservation
→ External Payment Gateway
```

따라서 이 프로젝트에서는 데이터 정합성을 보장하기 위해 다음 방식을 구분해서 사용한다.

```text
1. try/catch 블록 기반 직접 보상
2. DynamoDB Outbox + DynamoDB Stream 기반 비동기 보상
3. DynamoDB Outbox + DynamoDB Stream + SQS + Lambda Consumer 기반 비동기 보상
```

---

## 1. try/catch 블록 기반 직접 보상

### 사용 기준

`try/catch` 기반 직접 보상은 Outbox 구조가 없거나, 현재 요청 흐름 안에서 즉시 되돌려야 하는 작업이 있을 때 제한적으로 사용한다.

```text
A 작업 성공
→ B 작업 실패
→ A 작업을 직접 되돌림
```

예시는 다음과 같다.

```java
try {
  inventoryCommandOutboundPort.reserve(productId, quantity);

  paymentCommandOutboundPort.confirm(paymentKey);
} catch (Exception ex) {
  inventoryCommandOutboundPort.release(productId, quantity);
  throw ex;
}
```

이 방식은 단순하지만 다음 문제가 있다.

```text
1. 보상 로직이 ApplicationService 안에 직접 노출된다.
2. 보상 작업 자체가 실패할 수 있다.
3. 서버가 중간에 종료되면 보상 로직이 실행되지 않을 수 있다.
4. 재시도, DLQ, 관리자 재처리 흐름을 만들기 어렵다.
5. 도메인 간 정합성을 ApplicationService가 과도하게 책임지게 된다.
```

따라서 이 방식은 다음 조건에서만 사용한다.

```text
1. Outbox 구조가 아직 없는 경우
2. 같은 요청 흐름 안에서 반드시 즉시 되돌려야 하는 경우
3. 보상 실패 시에도 치명적인 데이터 불일치가 발생하지 않는 경우
4. 보상 대상 작업이 멱등성을 가지고 있는 경우
5. 흐름이 단순하고 짧은 경우
```

---

## 2. try/catch 사용 시 주의사항

### catch ignored 금지

보상 로직에서 예외를 무시하면 안 된다.

```java
try {
  inventoryCommandOutboundPort.release(productId, quantity);
} catch (Exception ignored) {
}
```

위 코드는 금지한다.

이유는 다음과 같다.

```text
재고 보상 실패
→ 예외 무시
→ 상위 로직은 성공으로 판단
→ Outbox DONE 또는 요청 성공 처리
→ 재시도 불가
→ 데이터 불일치 발생 가능
```

따라서 보상 실패는 반드시 상위로 전달하거나, 별도의 실패 상태로 기록해야 한다.

```java
try {
  inventoryCommandOutboundPort.release(productId, quantity);
} catch (Exception ex) {
  compensationLogService.markFailed(orderId, ex.getMessage());
  throw ex;
}
```

직접 보상 방식에서도 실패를 조용히 삼키지 않는다.

```text
실패를 숨기는 try/catch
→ 금지

실패를 기록하고 재시도 또는 수동 복구로 연결하는 try/catch
→ 허용
```

---

## 3. DynamoDB Outbox + DynamoDB Stream 기반 비동기 보상

### 사용 기준

DynamoDB Outbox 테이블과 DynamoDB Stream, Consumer Handler 구조가 완성되어 있다면 직접 `try/catch`로 보상 작업을 즉시 수행하기보다, 보상해야 할 작업을 Outbox Event로 남기는 방식을 우선한다.

```text
ApplicationService
→ 원본 도메인 상태 변경
→ Outbox Event 저장
→ DynamoDB Stream 발행
→ Consumer Handler 처리
→ 성공 시 DONE
→ 실패 시 FAILED / RETRY / DLQ
```

예시는 다음과 같다.

```text
Order CANCELLED
+ OrderCompensationOutbox CREATED
```

이후 Consumer가 다음 작업을 수행한다.

```text
1. 예약 재고 해제
2. 실제 재고 복구
3. 결제 환불 요청
4. 처리 성공 시 Outbox DONE
5. 처리 실패 시 Outbox FAILED
```

---

## 4. DynamoDB Outbox + DynamoDB Stream + SQS + Lambda Consumer 기반 비동기 보상

### 사용 기준

DynamoDB Stream에서 바로 Consumer Handler를 통해 처리할 수도 있지만, 중간에 SQS를 두면 비동기 처리 안정성이 더 좋아진다.

```text
ApplicationService
→ 원본 도메인 상태 변경
→ Outbox Event 저장
→ DynamoDB Stream 발행
→ Stream Handler가 SQS로 Message Publish
→ SQS Queue 적재
→ Lambda Consumer가 SQS Message Consume
→ 성공 시 Outbox DONE
→ 실패 시 SQS 재시도 / DLQ / Outbox FAILED
```

이 구조는 다음 상황에서 우선 사용한다.

```text
1. Consumer 처리 시간이 길 수 있는 경우
2. 외부 API 호출이 포함된 경우
3. 재시도와 DLQ가 필요한 경우
4. DynamoDB Stream 처리 실패를 직접 복구하기 어려운 경우
5. Consumer 처리량을 Queue 기반으로 조절하고 싶은 경우
6. 보상 처리와 원본 트랜잭션 흐름을 강하게 분리하고 싶은 경우
```

SQS를 중간에 두는 이유는 다음과 같다.

```text
1. 메시지를 안정적으로 버퍼링할 수 있다.
2. Lambda Consumer 실패 시 SQS 재시도 정책을 사용할 수 있다.
3. 반복 실패 메시지를 DLQ로 분리할 수 있다.
4. Consumer 장애가 원본 도메인 쓰기 흐름에 영향을 주지 않는다.
5. 메시지 단위 실패 처리를 할 수 있다.
```

---

## 5. SQS Consumer 처리 기준

SQS Consumer는 여러 메시지를 Batch로 받을 수 있다.

따라서 메시지 하나가 실패했다고 전체 Batch를 실패시키지 않는다.

```text
SQS Batch 수신
→ Message 단위로 처리
→ 성공한 Message는 제외
→ 실패한 Message만 BatchItemFailure로 반환
→ 실패한 Message만 SQS에서 재시도
```

예시는 다음과 같다.

```java
List<BatchItemFailure> failures = new ArrayList<>();

for (OrderOutboxConsumeMessage message : request.messages()) {
  try {
    ConsumeOrderOutboxRequest singleRequest =
        new ConsumeOrderOutboxRequest(List.of(message));

    orderEventApplicationService.consume(singleRequest);
  } catch (Exception e) {
    failures.add(new BatchItemFailure(message.messageId()));
  }
}

return new SQSBatchResponse(failures);
```

이 구조의 목적은 다음과 같다.

```text
1. 성공한 메시지까지 불필요하게 재시도하지 않는다.
2. 실패한 메시지만 SQS 재시도 대상으로 남긴다.
3. 특정 메시지 하나의 실패가 전체 Batch 실패로 번지지 않게 한다.
4. Consumer 처리의 멱등성과 안정성을 높인다.
```

---

## 6. Outbox 구조에서 try/catch의 역할

Outbox 또는 SQS 구조가 있다고 해서 `try/catch`가 완전히 사라지는 것은 아니다.

차이는 다음과 같다.

```text
나쁜 try/catch
→ 보상 실패를 숨기고 정상 처리하는 try/catch

좋은 try/catch
→ 실패 상태를 기록하고 재시도/DLQ로 연결하는 try/catch
```

Consumer 내부에서는 다음과 같은 `try/catch`가 필요하다.

```java
try {
  consumeOrderOutbox(messageResult);
  orderOutboxProcessorService.markDone(outboxId);
} catch (Exception ex) {
  orderOutboxProcessorService.markFailed(
      outboxId,
      ex.getClass().getSimpleName() + ": " + ex.getMessage()
  );
  throw ex;
}
```

이 구조의 목적은 다음과 같다.

```text
1. 실패 원인을 Outbox에 기록한다.
2. Consumer 처리 실패를 SQS 재시도 정책과 연결한다.
3. 반복 실패 시 DLQ 또는 관리자 재처리 대상으로 넘긴다.
4. 실패한 보상 작업이 조용히 유실되지 않도록 한다.
```

---

## 7. DynamoDB 트랜잭션 처리 기준

같은 도메인 내부의 상태 변경과 Outbox 생성은 가능하면 DynamoDB `TransactWriteItems`로 묶는다.

예시는 다음과 같다.

```text
Order 상태 변경
+ OrderOutbox 생성
```

또는

```text
Payment 상태 변경
+ PaymentOutbox 생성
```

이 경우 ApplicationService에서 직접 보상하기보다, CommandService 또는 TxnRepository가 다음 책임을 가진다.

```text
1. 조건부 업데이트
2. 버전 검증
3. 중복 요청 방지
4. 원본 상태 변경
5. Outbox 저장
```

즉, 같은 도메인 내부의 정합성은 `CommandService / TxnRepository`가 담당하고, 도메인 간 정합성은 `Outbox / Stream / SQS / Consumer`가 담당한다.

---

## 8. 도메인 간 보상 처리 기준

다른 도메인 또는 외부 API가 섞이면 하나의 DynamoDB 트랜잭션으로 묶지 않는다.

예시는 다음과 같다.

```text
Order DDB
Payment DDB
Inventory DDB
External Payment Gateway
```

이 경우에는 Saga 흐름으로 처리한다.

```text
1. 현재 도메인의 상태를 먼저 확정한다.
2. 다음 단계에 필요한 Outbox Event를 저장한다.
3. Stream Handler가 Outbox Event를 SQS로 전달한다.
4. SQS Consumer가 다음 도메인의 CommandService를 호출한다.
5. 실패하면 Outbox FAILED 상태로 남긴다.
6. SQS 재시도 또는 DLQ를 통해 복구한다.
```

---

## 9. 멱등성 필수 기준

Outbox Consumer와 SQS Consumer는 같은 메시지를 여러 번 처리할 수 있다.

따라서 Consumer가 호출하는 CommandService는 반드시 멱등성을 가져야 한다.

예시는 다음과 같다.

```text
1. orderId
2. paymentId
3. refundIdemKey
4. idempotencyKey
5. outboxId
6. messageId
```

이 중 하나 이상을 기준으로 중복 요청을 방지해야 한다.

예시는 다음과 같다.

```java
inventoryCommandOutboundPort.restock(
    RestockInventoryCommand.of(productId, quantity, refundIdemKey)
);
```

위 구조에서 `refundIdemKey`는 중복 재고 복구를 막기 위한 기준값으로 사용할 수 있다.

SQS는 적어도 한 번 이상 전달될 수 있으므로, Consumer는 다음을 전제로 구현한다.

```text
1. 같은 메시지가 여러 번 들어올 수 있다.
2. 이미 DONE 처리된 Outbox는 다시 처리하지 않는다.
3. 이미 처리된 Command는 성공처럼 반환한다.
4. 외부 API 호출은 idempotencyKey를 반드시 사용한다.
```

---

## 10. Order 기준 예시

### 결제 실패 보상

```text
결제 승인 실패
→ Order CANCELLED
→ Compensation Outbox 저장
→ DynamoDB Stream 발행
→ Stream Handler가 SQS Publish
→ SQS Consumer 처리
→ Reservation release
→ Inventory release
→ Outbox DONE
```

실패 시 흐름은 다음과 같다.

```text
Reservation release 실패
→ Outbox FAILED
→ SQS Message 실패 반환
→ SQS 재시도
→ 계속 실패 시 DLQ
```

중요한 점은 실패를 무시하지 않는 것이다.

```text
실패를 catch ignored로 삼키면 안 된다.
실패는 반드시 FAILED 상태 또는 SQS 실패 메시지로 남겨야 한다.
```

---

### 환불 보상

```text
Order REFUNDING
→ Refund Outbox 저장
→ DynamoDB Stream 발행
→ Stream Handler가 SQS Publish
→ SQS Consumer 처리
→ Payment refund 상태 업데이트
→ 외부 결제 환불 API 호출
→ Inventory restock
→ Order REFUNDED
→ Outbox DONE
```

이 흐름에서는 외부 결제 환불 API가 포함되므로, 반드시 멱등키가 필요하다.

```text
외부 환불 성공
→ Inventory restock 실패
→ SQS Consumer 재시도
→ 외부 환불 API 재호출 가능
```

따라서 다음 기준을 지킨다.

```text
1. refundIdemKey를 사용한다.
2. Payment refund 호출은 멱등해야 한다.
3. Inventory restock도 멱등해야 한다.
4. 실패 시 Outbox FAILED로 남긴다.
5. 실패한 SQS Message는 BatchItemFailure로 반환한다.
6. catch ignored는 사용하지 않는다.
```

---

## 11. 최종 선택 기준

### try/catch 직접 보상 사용

```text
1. Outbox 구조가 없는 경우
2. SQS 재시도 구조가 없는 경우
3. 현재 요청 흐름 안에서 즉시 되돌려야 하는 경우
4. 보상 실패가 치명적이지 않은 경우
5. 단순하고 짧은 흐름인 경우
```

### Outbox 기반 보상 사용

```text
1. Outbox 테이블이 존재하는 경우
2. DynamoDB Stream / Consumer Handler가 구성되어 있는 경우
3. 도메인 간 호출이 포함된 경우
4. 외부 API 호출이 포함된 경우
5. 데이터 정합성이 중요한 경우
```

### Outbox + SQS 기반 보상 사용

```text
1. Outbox 테이블이 존재하는 경우
2. DynamoDB Stream으로 변경 이벤트를 감지할 수 있는 경우
3. Stream Handler가 SQS로 메시지를 전달할 수 있는 경우
4. Lambda Consumer가 SQS 메시지를 처리하는 구조가 있는 경우
5. 재시도와 DLQ가 필요한 경우
6. 메시지 단위 실패 처리가 필요한 경우
7. 외부 API 호출 또는 긴 보상 흐름이 포함된 경우
```

---

## 12. 프로젝트 기준 결론

이 프로젝트에서는 Outbox 구조가 존재하는 도메인이라면 다음 방식을 우선한다.

```text
직접 try/catch로 보상해서 끝내는 방식
→ 지양

보상 Event를 Outbox에 저장하고 Consumer가 처리하는 방식
→ 사용

보상 Event를 Outbox에 저장하고 Stream Handler가 SQS로 전달한 뒤,
SQS Consumer가 처리하는 방식
→ 우선 사용
```

다만 Consumer 내부에서는 실패 기록과 재시도 연결을 위해 `try/catch`를 사용한다.

```text
ApplicationService try/catch
→ 직접 보상 목적이면 최소화

Outbox Consumer try/catch
→ 실패 기록 목적이면 사용

SQS Consumer try/catch
→ 실패한 메시지만 BatchItemFailure로 반환하기 위해 사용
```

최종 기준은 다음과 같다.

```text
같은 도메인 내부 정합성
→ DynamoDB TransactWriteItems / 조건부 업데이트

도메인 간 정합성
→ Outbox + Stream + Consumer

장기 보상 흐름
→ Outbox + Stream + SQS + Lambda Consumer

외부 API 포함 흐름
→ Outbox + SQS + 멱등키 + 재시도 + DLQ

catch ignored
→ 금지
```
