# Handler 작성 기준

루트 `AGENTS.md`와 [CreateChatbotMessageHandler](../chatbot/adapters/lambda/src/main/java/com/memecommerce/chatbot/adapters/lambda/CreateChatbotMessageHandler.java)를 기준으로 한다.

## HTTP Handler

1. `startedAtNanos`로 시간을 기록한다.
2. `try` 안에서 API Gateway 요청·인증·경로·QueryString·본문을 읽는다.
3. Body 요청은 원시 입력 DTO를 파싱하고 Converter로 Application Request를 만든다. GET/DELETE QueryString에 RequestDto를 추가하지 않는다.
4. 주입된 `applicationService`를 호출한다. Handler가 domain/infra 구현을 직접 참조하지 않는다.
5. 성공은 `StandardResponse`와 기존 `ApiSuccessResponses`로 반환한다. 기존 201·202·204, 쿠키와 헤더 계약을 보존한다.
6. `BusinessException`은 `ApiErrorResponses.from(exception, startedAtNanos)`으로 처리한다. 오류 코드 문자열로 상태를 추정하지 않는다. `CustomException`도 별도 catch에서 같은 메서드로 처리하여 플랫폼의 4xx·502 응답이 500으로 바뀌지 않게 한다.
7. 잘못된 JSON·입력은 400으로 처리한다. 예상하지 못한 예외는 `ApiErrorResponses.unexpected`로 기록하고 500으로 반환한다. 고객센터처럼 별도 공개 오류 코드가 있는 Handler는 해당 안전한 메시지를 유지한다.

Mapper는 `private static final ObjectMapper MAPPER`, 단일 유스케이스 필드는 `applicationService`, catch 변수는 `exception`을 사용한다. 주입 생성자는 null을 검사한다. 지연 초기화가 필요한 기존 Handler는 초기화 계약을 유지한다. 순서 주석은 짧은 한글 단계 주석을 사용한다.

`ApiGwV2RequestAdapter.body()`는 API Gateway의 Base64 본문을 UTF-8로 디코딩한다. 별도 디코딩이 있는 Handler에서는 중복 디코딩하지 않는다. 고객센터 Handler의 본문 크기 제한은 유지한다.

위임 Handler는 공통 Handler에 예외 처리를 위임한다. 이메일 인증 Handler는 기존 지원 클래스의 인증·쿠키 처리 흐름을 공유한다.

## Stream·SQS·Cognito·Authorizer

HTTP 응답 처리를 적용하지 않는다. 기존 이벤트 반환 타입과 실패 계약을 유지한다. 도메인 예외를 명시적으로 잡더라도 기존 실패 경로와 동일하게 처리한다.

- SQS의 `batchItemFailures`, FIFO에서 실패 이후 항목 처리 중단, visibility 변경과 재시도 유예를 유지한다.
- Stream의 실패 시 재전달·부분 실패 응답과 outbox 처리 순서를 유지한다.
- Cognito trigger는 원래 이벤트를 반환하고 Authorizer는 기존 허용·거부 정책을 유지한다.
- ExecutionBudget, 멱등성 키, 202 접수와 503 재시도 계약을 유지한다.
- HTTP 409만으로 재시도 여부를 판단하지 않는다. 주문 큐는 `OrderQueueRetryPolicy`에서 실제 처리 충돌과 서버 장애를 재시도하고, 재고 부족·가격 변경·구매 한도 초과는 업무 실패로 확정한다.

## 검증

```powershell
./scripts/verify-handler-conventions.ps1
./gradlew.bat compileJava test --offline --continue
```

규칙 검사는 의존 방향, 요청 파싱의 try 범위, 시간 변수, HTTP 도메인·플랫폼 예외 처리와 내부 오류 메시지 노출을 확인한다. 이벤트 재시도·인증·상태코드의 실제 동작은 기존 테스트와 공통 HTTP 회귀 테스트로 확인한다.

Java 형식은 google-java-format 1.24.0 기본 형식(2칸 들여쓰기)을 기준으로 한다. 클래스·라우트·요청 및 응답 계약은 형식 정리를 위해 변경하지 않는다.
