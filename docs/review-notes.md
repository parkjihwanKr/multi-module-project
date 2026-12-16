# 프로젝트 리뷰 노트

MeMeowHub의 업로드 구현과 배포 설정을 기준으로 정리했다.

## 1. 발급 요청과 S3 PUT의 요청·응답

| 단계 | 목적지 | 요청 본문 | 응답 본문 또는 결과 |
| --- | --- | --- | --- |
| URL 발급 `POST /v1/uploads/presign` | 브라우저 → API Gateway → File Lambda | JSON `FileRequestDto.PresignDto`. 최상위는 `workflowType`·`workflowPayload`·`files`이며, 파일별로 `clientFileId`·`filename`·`mimeType`·`size`·`type` 등을 전달한다. | `HTTP 200`과 JSON `StandardResponse<PresignResponse>`. `data.uploadIntentId`·`data.items[]`를 반환하며, 각 항목의 `url`이 Presigned URL이고 `key`·`headers`도 함께 온다. |
| 실제 업로드 `PUT` | 브라우저 → S3의 발급 URL | JSON 없이 `File` 바이트를 HTTP 본문에 담는다. `Content-Type` 같은 필요한 헤더를 함께 사용한다. | S3 `PutObject` 성공은 `HTTP 200`과 `ETag` 등 응답 헤더로 확인한다. 이 단계의 성공 응답에는 애플리케이션 JSON 본문이 없다. |
| 상품 초안 후속 처리 | 파일 워커 → File 테이블·Product | 발급 때 저장한 Outbox의 `workflowPayload`와 `expectedObjectKeys`를 사용한다. | 워커가 S3 객체를 확인한 뒤 File 메타데이터를 저장하고 상품 초안을 생성한다. 브라우저로 별도의 동기 JSON 응답을 보내는 단계가 아니다. |
| 판매자 증빙의 별도 등록 `POST /v1/uploads` | 브라우저 → File 등록 Lambda | PUT 성공 뒤 JSON `RegisterUploadedFilesRequestDto`를 보낸다. `files[]`의 필드는 `pubId`·`key`·`originalFilename`·`mimeType`·`size`·`type`이며 `productName`은 선택 필드다. | `HTTP 200`과 `StandardResponse<RegisterUploadedFilesResponseDto>`. `data.fileIds` 배열이 반환된다. |

[발급 요청 DTO](../file/api/file-api/src/main/java/com/memecommerce/file/api/dto/FileRequestDto.java) · [발급 핸들러](../file/adapters/lambda/src/main/java/com/memecommerce/file/adapters/lambda/UploadsPresignHandler.java) · [발급 응답 DTO](../file/contract/file-contract/src/main/java/com/memecommerce/file/contract/response/PresignResponse.java) · [프론트 PUT 구현](../../multi-module-project-front/prod-frontend/src/features/files/api/presignUploads.ts) · [S3 PutObject 계약](https://docs.aws.amazon.com/AmazonS3/latest/API/API_PutObject.html) · [별도 등록 핸들러](../file/adapters/lambda-create/src/main/java/com/memecommerce/file/adapters/lambda/create/RegisterUploadedFilesHandler.java)

### 상품 초안 발급 요청 JSON 예시

`workflowPayload`의 HTTP 타입은 **문자열**이다. 프론트가 초안 객체를 `JSON.stringify`한 뒤 바깥 요청 JSON에 넣는다. `clientFileId`는 초안의 이미지 참조를 해당 파일 요청과 연결하고, 백엔드가 이를 실제 S3 키로 바꿔 작업에 저장한다.

~~~json
{
  "workflowType": "PRODUCT_DRAFT_CREATE",
  "workflowPayload": "{\"productId\":\"b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0\",\"name\":\"스터디 머그컵\",\"description\":\"스터디용 머그컵입니다.\",\"price\":\"1000\",\"category\":\"GOODS\",\"color\":[\"BLACK\"],\"size\":[\"M\"],\"variants\":[{\"color\":\"BLACK\",\"size\":\"M\",\"quantity\":3}],\"saleStartAt\":\"2026-12-01T00:00:00Z\",\"saleEndAt\":\"2026-12-31T00:00:00Z\",\"tags\":[\"DAILY\"],\"searchable\":true,\"imageClientFileIds\":[\"image-1\"],\"certificateClientFileIds\":[],\"coverImageClientFileId\":\"image-1\",\"thumbnailClientFileId\":\"image-1\"}",
  "files": [
    {
      "clientFileId": "image-1",
      "filename": "mug.png",
      "mimeType": "image/png",
      "size": 102400,
      "type": "product-image",
      
      "productName": "스터디 머그컵",
      "productId": "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0"
    }
  ]
}
~~~

### 발급 성공 응답 JSON 예시

URL·키·식별자는 예시이며, 서명 쿼리는 축약했다. `filename`과 `mimeType`은 응답의 독립된 필드로 오지 않는다. MIME 관련 값은 `items[].headers["content-type"]`에서 확인할 수 있다.

~~~json
{
  "statusCode": 200,
  "ok": true,
  "data": {
    "uploadIntentId": "9fa9a231-3e8c-498d-a278-c765d102e3f5",
    "items": [
      {
        "url": "https://example-bucket.s3.ap-northeast-2.amazonaws.com/public/users/example-seller/products/b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0/images/2026/11/60fa9bf1-7a35-4607-9b2d-559e7327d875.png?X-Amz-Signature=REDACTED",
        "key": "public/users/example-seller/products/b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0/images/2026/11/60fa9bf1-7a35-4607-9b2d-559e7327d875.png",
        "headers": {
          "host": "example-bucket.s3.ap-northeast-2.amazonaws.com",
          "content-length": "102400",
          "content-type": "image/png",
          "x-amz-server-side-encryption": "AES256"
        }
      }
    ]
  },
  "message": "success"
}
~~~

브라우저는 위 URL로 `PUT`하면서 예시의 102400바이트 파일을 보낸다. `Host`와 `Content-Length`는 브라우저가 관리한다. PUT 성공은 업로드 저장 결과이며, 발급 POST의 JSON 응답과는 별개다. 판매자 증빙의 세 번째 HTTP 요청인 등록 POST 성공 JSON은 `{"statusCode":200,"ok":true,"data":{"fileIds":["example-file-id"]},"message":"success"}` 형태다. [표준 응답 계약](../common/api/src/main/java/com/memecommerce/common/api/response/StandardResponse.java) · [등록 응답 DTO](../file/api/file-api/src/main/java/com/memecommerce/file/api/dto/RegisterUploadedFilesResponseDto.java)

### 파일 이름과 메타데이터가 저장되는 시점

- **상품 초안 URL 발급 시점**에는 원본 파일명을 입력으로 받아 확장자 확인과 S3 키 생성에 사용한다. Outbox에는 작업 JSON과 예상 키를 쓰며, 상품의 `productFileMetas[]`에는 `key`·`contentType`·`size`를 넣는다. 상품 경로에서 원본 `filename`을 파일 메타데이터로 미리 File 테이블에 저장한다는 설명은 맞지 않는다. 예시의 상품 이미지 키는 원본 이름 대신 UUID와 확장자를 사용한다. [키 생성과 Outbox 발급 서비스](../file/app/file-app/src/main/java/com/memecommerce/file/app/FileApplicationServiceImplV1.java) · [작업 JSON 변환기](../file/app/file-app/src/main/java/com/memecommerce/file/app/converter/FileUploadWorkflowPayloadConverter.java)
- **상품 초안 업로드 이후** 워커가 예상 객체를 확인하고 상품 파일 메타데이터를 File 테이블에 쓴다. 상품 파일에 쓰는 공통 매퍼는 객체 키·MIME·크기·파일 ID 등을 기록하며, 독립된 `originalFilename` 필드는 없다. [상품 초안 소비 흐름](../file/app/file-event-app/src/main/java/com/memecommerce/file/app/event/FileEventApplicationServiceImplV1.java) · [File 테이블 매퍼](../file/infra/file-ddb-infra/src/main/java/com/memecommerce/file/infra/ddb/mapper/FileItemMapper.java)
- **원본 이름을 보존하는 경로도 있다.** 예를 들어 이모지 초안이나 판매자 증빙의 발급 작업은 변환된 Outbox JSON에 `originalFilename`을 포함할 수 있다. 별도 등록 `POST /v1/uploads`를 쓰는 판매자 증빙은 등록 요청의 `originalFilename`을 등록 저장소에서 레코드에 추가한다. [작업 JSON 변환기](../file/app/file-app/src/main/java/com/memecommerce/file/app/converter/FileUploadWorkflowPayloadConverter.java) · [파일 직접 등록 저장소](../file/infra/file-create-infra/src/main/java/com/memecommerce/file/infra/create/repository/FileCommandRepositoryV1.java)

파일 두 개를 올리면 일반적으로 **발급 POST 한 번과 파일별 PUT 두 번**이다. 브라우저의 CORS 사전 요청은 추가로 발생하거나 캐시될 수 있다. 상품 초안의 발급 JSON에는 초안을 만드는 데 필요한 정보도 들어가므로 구조가 복잡할 수 있다. 줄어드는 부담은 **파일 본문을 API Gateway와 Lambda에서 받아 S3로 다시 보내는 작업**이다. 기존 중계 방식의 브라우저 요청이 일반 `multipart/form-data`였다면, 여기서는 **파일 하나당 단일 PUT으로 S3에 직접 전송**한다. 한 객체를 여러 조각으로 보내는 S3 Multipart Upload와는 전송 방식이 다르다. [상품 초안 발급 요청](../../multi-module-project-front/prod-frontend/src/common/api/uploadProductDraftFiles.ts)

상품 초안은 `Outbox → DynamoDB Streams → 발행 Lambda → SQS → 소비 Lambda → 예상 객체 확인 → 초안 저장` 순서로 처리한다. 프로젝트의 파일 상한은 유형별 **5 MiB 이하 또는 10 MiB 이하**이며 프론트와 백엔드가 검사한다. [파일 이벤트 스택](../infra/cfn/file/file.yml) · [파일 크기 정책](../file/domain/file-domain/src/main/java/com/memecommerce/file/domain/policy/FileUploadPolicy.java)

## 2. 403과 404를 어디에서 봐야 하는가

일반적으로 403은 요청이 거부됐다는 뜻이고 404는 대상이 없다는 뜻이다. 이 프로젝트에서는 **어느 호스트에 어떤 메서드로 요청했는지**가 먼저다. Chrome DevTools의 **Network → Method, Status, Request URL → Response** 순서로 확인한다. 사전 요청이 실패하면 실제 PUT이 전송되지 않을 수 있다. 사전 요청이 캐시됐다면 Network 탭에 OPTIONS가 없어도 PUT은 정상적으로 전송될 수 있다. 캡처를 공유할 때는 URL의 서명 쿼리와 쿠키를 가린다. [S3 CORS 동작](https://docs.aws.amazon.com/AmazonS3/latest/userguide/cors.html)

| 실패한 요청 | 먼저 확인할 것 |
| --- | --- |
| API Gateway의 `OPTIONS` 또는 Presign `POST` | OPTIONS에서 막히면 **API CORS**의 Origin·POST·요청 헤더를 확인한다. POST가 401·403이면 세션 쿠키 전달, Authorizer, 핸들러의 접근 판단을 확인한다. 404면 API 호스트, 메서드, 스테이지와 Mapping을 확인한다. |
| S3의 `OPTIONS` 403 | 대상 버킷의 **S3 CORS**에서 실제 `Origin`, 요청 메서드 PUT, `Access-Control-Request-Headers`를 비교한다. 템플릿의 업로드 버킷 두 곳은 `https://memeowhub.com`을 허용한다. 로컬 주소나 다른 서브도메인에서만 실패할 때 실제 배포 규칙과 대조한다. |
| S3의 실제 `PUT` 403 | 읽을 수 있다면 S3 응답의 오류 코드를 먼저 본다. 예를 들어 `SignatureDoesNotMatch`는 메서드·URL·서명된 헤더 값, `ExpiredToken`은 서명에 사용한 임시 자격 증명의 만료, `AccessDenied`는 유효기간 메시지와 함께 IAM·버킷 정책을 확인한다. 브라우저가 응답 본문을 가리면 Network에서 실패한 메서드와 호스트부터 구분한다. |
| S3 객체 조회 `HEAD` 403·404 | 객체 유무 확인 단계에서 키·버킷과 조회 자격을 함께 본다. 객체가 없을 때 호출자에게 `s3:ListBucket`이 있으면 404, 없으면 403을 받을 수 있다. 현재 공용 S3 어댑터의 `exists`는 404를 누락으로 처리하고 그 외 S3 예외는 오류로 전파한다. |
| CloudFront 화면 직접 진입 403·404 | **Origin Path, OAC·버킷 정책, 배포의 오류 매핑**을 확인한다. 현재 프론트 워크플로는 S3 origin의 403·404를 `/index.html`과 HTTP 200으로 매핑한다. React는 원래 경로를 보고 `/403` 또는 미등록 경로의 404 화면을 렌더링한다. 같은 배포에서 누락된 JS·이미지까지 HTML로 돌아올 수 있으므로 상태와 응답 `Content-Type`을 함께 본다. |

CloudFront OAC는 **CloudFront → S3** 읽기 경로의 서명 설정이다. 브라우저의 **S3 직접 PUT**은 발급 URL의 서명을 사용한다. CORS 설정은 브라우저가 다른 Origin에서 요청하고 응답을 읽을 수 있는지 결정하며, S3 객체에 대한 업로드 권한은 SigV4와 IAM·버킷 정책이 결정한다. [파일 버킷과 API 설정](../infra/cfn/file/file.yml) · [S3 CORS 오류](https://docs.aws.amazon.com/AmazonS3/latest/userguide/cors-troubleshooting.html) · [S3 HEAD 동작](https://docs.aws.amazon.com/AmazonS3/latest/API/API_HeadObject.html) · [S3 어댑터](../platform/aws/s3/src/main/java/com/memecommerce/platform/aws/s3/S3ObjectStorage.java) · [CloudFront 응답 코드 매핑](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/custom-error-pages-response-code.html) · [프론트 배포 설정](../../multi-module-project-front/.github/workflows/deploy-prod-frontend.yml)

### CloudFront OAC와 S3 원본 접근

**OAC(Origin Access Control)**는 CloudFront가 원본에 보내는 요청의 서명 방식을 정하는 설정이다. MeMeowHub는 S3 REST 원본에 `SigningProtocol: sigv4`와 `SigningBehavior: always`를 적용한다. 브라우저 요청에 사용할 캐시가 있으면 CloudFront가 캐시에서 응답한다. 원본 조회가 필요하면 CloudFront가 S3에 보낼 요청에 SigV4 서명을 붙인다. SigV4는 AWS 자격 증명에서 파생한 키와 HTTP 메서드·객체 경로 등 서명 대상 정보를 이용해 검증값을 만든다. [AWS CloudFront OAC](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/private-content-restricting-access-to-s3.html) · [AWS SigV4 서명 절차](https://docs.aws.amazon.com/IAM/latest/UserGuide/reference_sigv-create-signed-request.html)

S3는 **서명으로 요청을 인증**하고, **버킷 정책으로 객체 읽기 권한을 확인**한다. 파일 버킷 정책은 CloudFront 서비스 주체(`cloudfront.amazonaws.com`)에 `s3:GetObject`를 허용하고, `AWS:SourceArn`이 지정된 배포 ARN과 일치할 때만 그 허용을 적용한다. 다른 CloudFront 배포가 유효하게 서명해도 이 정책의 읽기 권한을 사용할 수 없다. [파일 배포의 OAC·버킷 정책](../infra/cfn/file/file.yml#L188)

- **운영 프론트 제공** — 브라우저가 CloudFront에 `/index.html`을 요청하면, 원본 조회 시 CloudFront가 Origin Path `/prod`를 붙여 S3의 `prod/index.html`을 읽는다. 같은 배포에서 JavaScript·CSS 등 정적 자산도 제공한다. [운영 프론트 배포 워크플로](../../multi-module-project-front/.github/workflows/deploy-prod-frontend.yml#L288)
- **상품 이미지 제공** — 브라우저가 CloudFront의 이미지 URL을 요청한다. 캐시에서 제공할 수 있으면 바로 응답하고, 원본 조회가 필요하면 CloudFront가 서명한 요청으로 S3에서 이미지를 가져온다. 뷰어는 CloudFront에서 파일을 받고 S3 원본은 비공개로 유지한다. [파일 배포 설정](../infra/cfn/file/file.yml#L197)

## 3. SigV4 서명이 지켜주는 범위

1. **발급** — File Lambda의 SDK가 Lambda 자격 증명으로 메서드, 객체 경로와 호스트, 쿼리와 만료, 서명할 헤더를 바탕으로 요청에 서명한다. URL의 대표 항목은 서명 시각 `X-Amz-Date`, 유효 초 `X-Amz-Expires`, 서명된 헤더 이름 `X-Amz-SignedHeaders`, 서명 `X-Amz-Signature`다.
2. **사용** — 브라우저는 URL과 필요한 헤더를 사용해 PUT한다. S3는 실제 요청 조건과 서명을 대조하고, 자격 증명의 유효기간 및 IAM·버킷 정책도 확인한다. 코드에 설정된 서명 기간은 10분이며, 서명에 사용한 임시 자격 증명이 먼저 만료되면 URL도 먼저 만료된다.
3. **현재 확인한 조건** — 로컬 AWS SDK 발급 결과에 `content-length`·`content-type`·`host`·`x-amz-server-side-encryption`이 포함됐다. 브라우저는 Host와 Content-Length를 직접 지정하는 대신 URL과 `File` 본문으로 결정한다. 길이와 MIME 조건만으로 파일 바이트가 의도한 파일인지, 실제 형식이 올바른지는 확인할 수 없다.

서명은 **요청 조건이 바뀌었는지** 확인한다. URL을 들고 온 사람이 발급받은 앱 로그인 사용자와 같은지는 S3가 확인하지 않는다. 유효한 URL과 서명 조건을 가진 다른 사용자도 요청할 수 있다. 즉, URL의 유출은 서명 위조와 별개의 문제다. [프로젝트 발급 구현](../file/infra/file-s3-infra/src/main/java/com/memecommerce/file/infra/s3/service/PresignServiceImplV1.java) · [AWS SigV4 요청 구성](https://docs.aws.amazon.com/IAM/latest/UserGuide/reference_sigv-create-signed-request.html) · [Presigned URL 권한과 만료](https://docs.aws.amazon.com/AmazonS3/latest/userguide/using-presigned-url.html)

## 4. URL 유출과 재사용을 줄이는 방법

현재 코드에서는 인증 후 발급, 서버가 정한 객체 키, 대상 PUT 서명, 10분 유효기간 설정, 버킷 퍼블릭 액세스 차단을 확인했다. 이 조건은 접근 범위를 줄인다. URL 쿼리를 로그·오류 메시지·HAR·화면 캡처에 그대로 남기는지 확인하고, 운영 기록에는 전체 URL 대신 작업 식별자와 필요한 오류 정보만 기록한다. [발급 서비스](../file/app/file-app/src/main/java/com/memecommerce/file/app/FileApplicationServiceImplV1.java) · [버킷 설정](../infra/cfn/file/file.yml)

| 추가 방어 | 줄이는 위험 | 남는 조건 |
| --- | --- | --- |
| 업무에 필요한 만큼만 TTL을 주고, 필요하면 업로드 범위에 `s3:signatureAge` 정책 적용 | 유출된 URL의 재사용 시간 | 정상 업로드에 필요한 시간과 재발급 방식이 필요하다. 버킷의 다른 작업도 영향을 받을 수 있어 범위를 제한한다. |
| 고유 키를 사용하고 신규 업로드에 `If-None-Match: *`를 서명에 포함 | 같은 키의 두 번째 쓰기와 덮어쓰기 | 객체가 아직 없으면 URL을 가진 쪽이 먼저 성공할 수 있다. 객체가 이미 있으면 412가 반환되며, 브라우저가 이 헤더를 보낼 수 있도록 CORS도 확인한다. |
| 정상 클라이언트가 계산한 체크섬을 발급 요청에 받고 그 체크섬 헤더를 서명에 포함 | 유출된 URL로 같은 길이의 다른 파일을 올리는 위험 | 정상 파일 자체의 재전송과 파일 안전성은 별도 문제다. |
| 비공개 임시 키에 업로드하고 워커가 실제 크기·형식·체크섬을 검증한 뒤 승인된 키로 게시 | 잘못된 파일이 상품에 연결되거나 바로 노출되는 위험 | 검증 중 상태와 실패한 임시 객체 정리 절차가 필요하다. |

유출을 확인하면 해당 업로드 작업의 후속 반영을 막고, 새 객체 키로 URL을 다시 발급하는 절차를 고려한다. 앱에서 작업을 취소하거나 새 URL을 발급해도 기존 URL의 S3 서명이 자동으로 무효화되지는 않는다. 즉시 차단해야 한다면 해당 키의 PUT을 거부하는 정책처럼 영향 범위를 좁힌 조치를 검토한다. 현재 문서는 개선안을 정리하며 해당 정책을 배포하지 않았다. [AWS 서명 나이 제한](https://docs.aws.amazon.com/prescriptive-guidance/latest/presigned-url-best-practices/additional-guardrails.html) · [S3 조건부 쓰기](https://docs.aws.amazon.com/AmazonS3/latest/userguide/conditional-writes.html) · [S3 업로드 체크섬](https://docs.aws.amazon.com/AmazonS3/latest/API/API_PutObject.html)

## 5. Cognito 로그인과 서버 세션 인가

| 단계 | 현재 처리 방식 |
| --- | --- |
| 로그인 시작 | 브라우저가 `GET /v1/auth/login`으로 이동한다. Login Lambda가 Cognito `/oauth2/authorize`로 리다이렉트한다. Kakao는 Cognito User Pool에 OIDC IdP로 등록되어 있다. |
| 콜백과 세션 발급 | `GET /v1/auth/callback`에서 Lambda가 authorization code를 Cognito `/oauth2/token`에 보내 토큰으로 교환한다. 앱 사용자를 찾거나 생성한 뒤 역할·닉네임·공개 ID와 함께 서버 세션을 저장한다. 응답은 `Set-Cookie`로 세션 ID를 보내고 프론트로 리다이렉트한다. |
| 브라우저 | `__Host-sessionId`에 `Secure`·`HttpOnly`·`SameSite=Lax`·`Path=/`를 설정하고 `Domain`을 생략한다. 브라우저는 API 호스트에 쿠키를 보관한다. 프론트는 `credentials: include`로 보호 API를 호출한다. 교차 오리진 요청은 Gateway의 허용 오리진 및 credentials 설정에도 의존한다. |
| 보호 요청 | API Gateway HTTP API의 CUSTOM Lambda Authorizer가 쿠키에서 세션 ID를 읽는다. 캐시 미스 시 ID를 해시해 DynamoDB `sessionId-index` GSI를 조회하고 `WEB_PREFIX` 타입과 `expiresAt`을 확인한다. 조회 대상은 `userSub`·`sessionType`·`role`·`pubId`·`nickname`·`expiresAt`이며 그중 `sub`·`role`·`pubId`·`nickname`을 통합 Lambda의 인가 컨텍스트로 넘긴다. 이 단계에는 토큰 복호화나 Cognito 호출이 없다. |
| 업무 인가 | 업무 핸들러가 Authorizer 컨텍스트에서 호출자를 읽는다. 카탈로그 정책 위반은 관리자 역할을, 주문 상세는 요청자의 `sub`와 주문 소유자의 `sub`가 일치하는지 검사한다. 마이페이지 본문의 역할은 별도 User 조회 결과다. |
| 갱신 | `POST /v1/auth/refresh`에서 기존 세션 전체를 읽고 refresh token을 복호화한다. 세션의 남은 수명을 확인한 뒤 Cognito 토큰 갱신을 요청한다. 응답의 `sub`가 세션 사용자와 같은지 검사하고 User를 다시 읽어 역할을 포함한 스냅샷을 다시 저장한다. 같은 세션 ID와 남은 수명으로 쿠키를 발급한다. Cognito 응답에 새 refresh token이 있으면 사용하고, 없으면 기존 토큰을 사용한다. |
| 로그아웃 | `POST /v1/auth/logout`에서 세션 조회·복호화 후 Cognito refresh token 폐기를 요청한다. 성공하면 `userSub + sessionType`으로 세션을 삭제하고 쿠키 만료 응답을 보낸다. Cognito 폐기 실패는 그 뒤의 세션 삭제와 쿠키 만료 응답을 중단시킬 수 있다. |

프론트 초기 진입은 `GET /v1/users/me`로 로그인 상태를 확인하며 실패하면 guest로 전환한다. 이미 로그인된 상태에서 `authorize()`로 감싼 API 호출이 `HttpError` 401을 반환할 때 한 번 갱신하고 원 요청을 재시도한다. 403은 갱신 대상으로 처리하지 않는다. 진행 중인 갱신 Promise는 같은 실행 컨텍스트의 호출끼리 공유한다. 보호 요청은 새 `__Host-sessionId`를 읽고, 갱신·로그아웃 핸들러에는 이전 쿠키 이름을 읽는 호환 분기가 있다. [Cognito 설정](../infra/cfn/user/auth.yml) · [User API](../infra/cfn/user/user.yml) · [Session Authorizer](../user/adapters/lambda-auth-refresh/src/main/java/com/memecommerce/user/adapters/lambda/auth/session/SessionAuthorizerHandler.java) · [프론트 인증 상태](../../multi-module-project-front/prod-frontend/src/features/auth/components/AuthProvider.tsx)

Cognito가 맡은 범위는 IdP 연동과 OAuth 토큰 수명 관리다. 앱에서 이어서 관리할 범위는 OAuth 시작 요청과 콜백의 연결, 세션 수명, 역할 반영과 폐기다. 현재 `LoginHandlerV2`는 `state`를 만들지만 확인한 콜백 경로에서는 브라우저에 연결한 값과 대조하는 처리나 PKCE 코드 검증을 확인하지 못했다. 이 항목은 구현 확인 과제로 남긴다. [로그인 핸들러](../user/adapters/lambda-auth/src/main/java/com/memecommerce/user/adapters/lambda/auth/login/LoginHandlerV2.java) · [콜백 서비스](../user/infra/auth-callback-infra/src/main/java/com/memeocmmerce/user/infra/auth/callback/service/AuthCallbackServiceImplV1.java) · [검토 실습 질문](review-notes-questions.md)

## 6. AWS KMS 자동 키 회전과 세션 토큰

1. **설정**. 일반 및 비용 최적화 Session CloudFormation에 고객 관리형 대칭 KMS 키와 `EnableKeyRotation: true`가 있다. `RotationPeriodInDays`를 지정하지 않아 이 설정대로 배포하면 AWS 기본 주기인 365일이 적용된다. User 스택은 `SessionKmsKeyArn`을 해당 Lambda의 `SESSION_KMS_KEY_ID`에 전달한다. 배포 환경의 키 상태와 회전 이력은 별도 확인 대상이다. [일반 Session 스택](../infra/cfn/session/session.yml) · [비용 최적화 Session 스택](../infra/cfn/session/cost-optimized-session.yml) · [User 스택](../infra/cfn/user/user.yml)
2. **암호화**. 세션 저장 시 `KmsSessionRefreshTokenCipher`가 KMS `Encrypt`에 키 ARN과 `purpose=session-refresh-token`, `userSub`, `sessionType`을 암호화 컨텍스트로 전달한다. DynamoDB에는 암호문을 Base64 인코딩해 `kms:v1:` 접두어와 함께 저장하며, 세션 ID는 별도로 해시한다. DynamoDB 테이블의 저장 시 암호화(SSE)도 켜져 있고, 이 애플리케이션 계층 암호화와 별개의 설정이다. [암복호화 구현](../session/infra/session-infra/src/main/java/com/memecomerce/session/infra/crypto/KmsSessionRefreshTokenCipher.java) · [세션 저장소](../session/infra/session-infra/src/main/java/com/memecomerce/session/infra/repository/SessionRepositoryImplV1.java)
3. **자동 회전**. KMS가 동일한 논리 키 ID·ARN 아래 새 키 재료를 생성한다. 이후 `Encrypt`는 새 재료를 사용한다. 기존 암호문으로 `Decrypt`를 호출하면 같은 암호화 컨텍스트가 필요하고, KMS가 해당 암호문을 만들 때 사용한 이전 재료를 선택한다. 자동 회전 자체로 DynamoDB 레코드를 일괄 재암호화하거나 Lambda 설정을 교체할 필요가 없다. [AWS KMS 자동 키 회전](https://docs.aws.amazon.com/kms/latest/developerguide/rotate-keys.html)
4. **회전 범위**. `kms:v1:`는 앱의 저장 형식을 표시한다. 갱신 경로가 세션을 다시 저장할 때는 그 시점의 키 재료로 다시 암호화한다. Cognito의 refresh token 교체나 쿠키에 쓰는 세션 ID 교체는 KMS 회전과 별개다. 현재 갱신은 세션 ID를 유지하고, Cognito 앱 클라이언트 템플릿에는 `RefreshTokenRotation`이 명시되어 있지 않다. Cipher는 접두어가 없는 레거시 저장값을 그대로 반환하는 호환 분기를 가지고 있다. [갱신 서비스](../user/app/auth-refresh-app/src/main/java/com/memecommerce/user/app/auth/refresh/AuthRefreshApplicationServiceImplV1.java) · [Cognito 앱 클라이언트](../infra/cfn/user/auth.yml)

## 7. 면접 전 세 가지 검증의 코드 대조

아래는 프론트 코드, Lambda·서비스 구현과 CloudFormation에 따른 동작이다. 운영 AWS의 응답·지연·설정 상태는 재현 대상이다.

### 7.1 로그인부터 보호 API까지

`/v1/auth/login → Cognito/Kakao → /v1/auth/callback → Set-Cookie → 프론트 복귀 → /v1/users/me` 순서다. AuthProvider가 최초 `/me`의 성공 응답으로 로그인 상태와 사용자 데이터를 채운다. 이어서 마이페이지는 `/v1/my-page`를 호출하고, 해당 Handler는 세션 인가 컨텍스트의 `sub`로 일곱 도메인 조회를 시작한다. `/me`와 마이페이지는 서로 다른 API의 Authorizer TTL을 사용하므로 요청별 기록을 분리한다. [내 정보 API 호출](../../multi-module-project-front/prod-frontend/src/features/users/api/getMyInfo.ts) · [마이페이지 API 정의](../infra/cfn/mypage/mypage.yml)

### 7.2 401과 403이 생기는 지점

| 재현 조건 | 코드와 AWS 규약으로 예상하는 응답 | Lambda 진입 범위 |
| --- | --- | --- |
| 보호 API 요청에 `Cookie` 헤더가 없음 | **401**. Gateway에 설정된 identity source가 빠졌다. 브라우저가 만료 쿠키를 보내지 않으면 이 케이스가 된다. | Authorizer와 업무 Lambda 모두 실행 전이다. |
| `Cookie` 헤더는 있으나 세션 쿠키가 없거나, 세션 미존재·만료·타입 불일치 | **403**. 캐시 미스 또는 TTL 0에서 Authorizer가 `isAuthorized: false`를 반환한다. 캐시된 허용이 있으면 이전 결정이 재사용될 수 있다. | Authorizer가 확인하고 업무 Lambda 진입을 차단한다. |
| 일반 회원이 카탈로그 관리자 기능에 접근 | 세션 인가는 통과하고, 정책 위반 API에서 **403** `COMMERCE-CATALOG-019`를 반환한다. | 업무 Lambda 내 정책 위반 서비스에서 관리자 역할을 확인한다. |
| 로그인 사용자가 실제 존재하는 타인 주문을 조회 | 세션 인가는 통과하고, 상세 조회 정책에서 **403** `ORDER-008`을 반환한다. | 업무 Lambda 내 `GetOrderPolicyImplV1`이 주문 소유자를 확인한다. |
| Authorizer의 세션 저장소 오류 | 5xx 계열이다. Authorizer가 인프라 오류를 거부 응답으로 변환하지 않고 예외로 전파한다. | 업무 Lambda 실행 전이다. |

보호 경로의 401·403과 별도로, 업무 Lambda 진입 후 인증 컨텍스트가 누락된 경우 자체 403을 반환하는 방어 코드도 있다. 코드가 같은 403이어도 Gateway 단계인지 업무 응답 JSON의 도메인 오류인지 요청 ID와 Lambda 로그를 함께 확인한다. 프론트의 갱신은 401에만 연결되어 있어 만료·삭제된 세션이 403으로 나타나는 경우 자동 갱신 경로를 타지 않는다. [AWS Lambda Authorizer](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-lambda-authorizer.html) · [카탈로그 관리자 정책](../commerce-catalog/app/commerce-catalog-app/src/main/java/com/memecommerce/commerce/catalog/app/MarkCommerceCatalogPolicyViolationApplicationServiceImplV1.java) · [주문 소유권 정책](../order/app/order-query-app/src/main/java/com/memecommerce/order/app/query/policy/GetOrderPolicyImplV1.java)

### 7.3 캐시, 로그아웃, 역할 변경이 반영되는 시점

| 정의 | TTL | 검토 결과 |
| --- | --- | --- |
| User CUSTOM Authorizer | 900초 | identity source는 전체 `Cookie` 헤더이며 `$context.routeKey`가 없다. 같은 Authorizer를 쓰는 라우트에서 같은 캐시 키면 허용·거부 결정과 컨텍스트를 재사용할 수 있다. `expiresAt`도 캐시 미스에서 확인한다. |
| 일반 Order V1/V2, MyPage, 일반 Commerce Catalog | 0초 | 매 요청에서 Authorizer를 실행한다. 세션을 GSI로 읽기 때문에 방금 발급·수정·삭제한 세션은 인덱스 반영 시차가 생길 수 있다. |

[User 템플릿](../infra/cfn/user/user.yml) · [Order 템플릿](../infra/cfn/order/order.yml) · [MyPage 템플릿](../infra/cfn/mypage/mypage.yml) · [Commerce Catalog 템플릿](../infra/cfn/commercecatalog/commerce.catalog.yml) · [AWS Authorizer 캐시 규칙](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-lambda-authorizer.html#http-api-lambda-authorizer.caching)

- **로그아웃 성공**. 정상 브라우저가 쿠키를 삭제한 뒤에는 보통 같은 캐시 키의 쿠키를 다시 보내지 않는다. 인가 무효화 여부는 삭제 전 쿠키가 동일하게 제출되는 경우까지 따로 검증한다. User API에서 아직 유효한 캐시가 있으면 DynamoDB에서 세션을 지운 뒤에도 이전 허용을 재사용할 수 있다. 확인한 로그아웃 흐름에서 Gateway Authorizer 캐시 삭제를 수행하는 호출은 찾지 못했다. [로그아웃 서비스](../user/app/auth-logout-app/src/main/java/com/memecommerce/user/app/auth/logout/AuthLogoutApplicationServiceImplV1.java)
- **역할 변경**. `PATCH /v1/users/role`은 판매자·일러스트레이터 증빙 신청이며, 응답에 기존 역할을 돌려준다. 이 경로를 실제 역할 변경 테스트로 사용하면 결과를 오해할 수 있다. User DB에서 실제 역할이 바뀐 뒤에도 기존 세션의 `role`은 스냅샷이다. 확인한 갱신과 재로그인은 최신 User 역할로 세션을 쓰지만, 갱신 후 세션 ID가 같으면 User의 기존 캐시가 계속 쓰일 수 있다. 역할의 즉시 세션 동기화나 캐시 무효화가 보장되는 구현은 확인하지 못했다. [역할 신청 구현](../user/app/user-app/src/main/java/com/memecommerce/user/app/UserApplicationServiceImplV1.java) · [세션 갱신 서비스](../user/app/auth-refresh-app/src/main/java/com/memecommerce/user/app/auth/refresh/AuthRefreshApplicationServiceImplV1.java)
- **반영 속도에 대한 결론**. TTL 0은 Gateway 캐시 재사용을 없앤다. GSI의 시차와 세션에 저장된 역할은 여전히 별개의 문제다. 즉시 폐기가 필요한 권한에는 캐시 TTL뿐 아니라 권위 있는 키 조회 경로와 역할 변경 시 세션 갱신·폐기 정책이 필요하다. 실제 확인 순서와 지연 측정은 [리뷰 노트 실습 질문](review-notes-questions.md)에 정리했다.

## 8. 주문·검색·배포의 기술적 의사결정

일반 주문은 `POST /v2/orders/prepare`, 기본 폭주 주문은 General 스택의 이모지 폭주 경로, Best Practice는 전용 이모지 폭주 스택을 기준으로 한다. [일반 주문 인프라 그림](project-interview-guide.md#일반-주문-인프라) · [Best Practice 폭주 주문 인프라 그림](project-interview-guide.md#best-practice-폭주-주문-인프라)

### 8.1 동기 주문 준비와 비동기 접수

일반 주문 준비 API `POST /v2/orders/prepare`는 단일 `PRODUCT` 요청을 FIFO 큐에 접수해 `202 Accepted`를 반환한다. 그 외 지원 요청은 주문을 동기로 준비해 `200 OK`로 결과를 반환한다. 이모지 폭주 경로에서 `202`를 받은 클라이언트는 접수 상태와 주문 상세를 조회해 실제 준비 완료를 확인한 뒤 결제 승인으로 넘어간다.

[일반 주문 API와 상태 조회](backend-api-spec.md#order) · [Burst 결제 승인](../payment/docs/burst-payment-process.md)

### 8.2 FIFO 그룹과 소비 병렬성

General은 같은 이모지의 주문을 하나의 FIFO 그룹에 넣는다. 그룹 내부는 순차 처리되므로 Lambda 최대 동시성을 10에서 32로 올려도 이 그룹의 병렬성은 늘지 않는다. Best Practice는 구매자·이모지 조합으로 그룹을 나눠 서로 다른 구매자의 주문을 병렬로 처리한다. 그룹 내부 순서는 유지되며, 이모지 전체에 선착순이 필요하면 상품 기준의 순서를 어디서 보장할지 별도로 정해야 한다.

[FIFO 그룹과 실측 병목](../order/docs/burst-emoji-item-order-comparison.md#general-인프라-한계와-cost-optimizer의-개선-범위)

### 8.3 접수 응답 유실과 중복 처리

HTTP 500이나 타임아웃 이후에도 주문이 이미 접수됐을 수 있다. 같은 `Idempotency-Key`로 상태를 조회하고, 재요청이 필요하면 기존 키와 같은 본문을 사용한다. 서버는 같은 키에 다른 내용을 거부하며, 큐 발행과 주문 준비의 재시도 상태를 각각 관리한다.

FIFO 배치에서 재시도할 오류가 나면 그 지점에서 소비를 멈춘다. 실패 메시지와 뒤쪽의 미처리 메시지를 실패 목록에 포함하며, 이미 성공한 앞쪽 메시지는 목록에서 제외한다. 이렇게 뒤쪽 메시지가 실패한 메시지보다 먼저 처리되는 상황을 피한다.

[접수와 발행 구현](../order/infra/order-prepare-infra/src/main/java/com/memecommerce/order/infra/prepare/queue/CostOptimizedEmojiItemOrderQueueServiceImplV1.java) · [FIFO 소비 구현](../order/adapters/lambda-consumer-event/src/main/java/com/memecommerce/order/adapters/lambda/burst/prepare/ConsumeCostOptimizedBurstEmojiItemOrderQueueHandler.java)

### 8.4 재고 경쟁과 결제 복구

실물 상품 재고 예약은 가용 재고가 요청량 이상일 때만 차감하도록 DynamoDB에 조건을 건다. 주문·예약·재고 변경·Outbox를 한 트랜잭션으로 묶어 마지막 재고를 경쟁하는 주문 중 조건을 만족한 쓰기만 반영한다.

PG 승인 후 내부 DB 쓰기에 실패하면 같은 멱등 키와 결제 키로 재시도한다. 기존 PG 승인 결과와 내부 결제 상태를 확인하고 남은 저장을 이어가는 방식으로 같은 결제를 식별한다.

[주문 쓰기 정합성](project-interview-guide.md#dynamodb-조회와-쓰기-정합성) · [Burst 결제 승인](../payment/docs/burst-payment-process.md)

### 8.5 전환, 롤백과 드레이닝

Blue–Green 테스트 라우터는 처음 주문을 받은 경로를 원장에 남긴다. 롤백 후 신규 접수는 General로 돌아가며, 이미 Best Practice에 접수된 주문의 조회와 재시도는 원래 경로에서 이어간다. FIFO·DLQ와 접수·재시도 테이블의 미완료 작업을 확인한 뒤 드레이닝을 마무리한다.

개별 큐와 Lambda의 적체는 각각 관리할 수 있다. Session·Catalog·Orders·Order Outbox는 공유하므로, Orders 쓰기 스로틀처럼 공유 자원의 병목은 일반 주문에도 영향을 줄 수 있다.

[Blue–Green 전환 운영](../scripts/burst-best-practice-emoji-item/README.md#blue-green-test-entry-point)

### 8.6 접수율과 주문 확인율

General의 50건 시나리오 5회에서 250건 중 217건에 `202`가 반환됐고 40건이 300초 안에 주문으로 확인됐다. 첫 1초 실제 발송량은 평균 21.6건이었으며 관측 기한을 넘긴 건의 최종 결과는 확인되지 않았다. Cost Optimizer의 별도 실측 두 번에서는 각각 100 RPS로 2초간 발송한 200건의 주문을 모두 확인했다. 발송 조건이 달라 두 구성의 개선율을 계산하려면 같은 조건에서 비교해야 한다. Best Practice의 100 RPS × 5초는 문서에 정의된 테스트 시나리오다.

접수 이후 병목을 확인하려면 실제 발송률과 접수 p95, 주문 확인 p95, 300초 내 확인율을 함께 본다. 접수가 빠른데 주문 확인이 늦다면 큐 적체, 소비 Lambda의 실제 동시 실행 수, DynamoDB 스로틀을 확인한다.

[부하 실측과 해석](../order/docs/burst-emoji-item-order-comparison.md) · [Best Practice 부하 조건](../scripts/burst-best-practice-emoji-item/README.md#부하-테스트)

### 8.7 주문과 PG 승인 사이의 정합성

결제 Lambda는 주문 소유자와 서버에 저장된 주문 총액을 확인하고, 그 금액으로 PG 승인을 요청한다. 응답의 주문 정보와 금액을 검증한 뒤 결제 레코드와 `PAYMENT_CONFIRMED` Outbox를 하나의 DynamoDB 트랜잭션으로 저장한다.

승인 결과가 불명확한 요청의 재시도는 같은 결제 키로 기존 PG 결과를 조회한다. 주문 ID와 결제 키가 일치하고 PG 상태가 `DONE`이면 내부 저장을 이어가며, 미확정 상태에서는 성공 반영을 보류한다. 결제와 Outbox가 저장된 다음 소비 워커가 주문을 `PAID`로, 재고 예약을 `CONSUMED`로 반영한다.

[결제 승인 서비스](../payment/app/payment-app/src/main/java/com/memecommerce/payment/app/ConfirmOrderPaymentApplicationServiceImplV1.java) · [로컬 연계 검증](../payment/docs/burst-order-payment-local-tests.md)

### 8.8 Outbox의 재전달과 장애 복구

업무 레코드와 Outbox를 함께 저장해 아직 발행하지 않은 이벤트를 남긴다. 기존 결제 발행 경로는 SQS 발행 예외가 나면 `PROCESSING`을 `PENDING`으로 되돌려 Stream 재전달에서 다시 발행한다. 재시도 저장소를 사용하는 경로는 발행과 소비 작업을 따로 선점하고 실패 코드와 다음 시도 시각을 기록한다.

워커가 강제 종료되면 예외 처리 코드가 실행되지 않을 수 있다. 선점 기한이 지나면 다른 워커가 인수할 수 있고, 이전 워커의 늦은 상태 변경은 선점 토큰과 기한 조건으로 막는다. DLQ 재전송 전에는 결제·주문·예약 상태를 대조한다. 주문이 이미 `PAID`이고 예약이 `CONSUMED`면 재고 차감을 반복하지 않고 남은 후속 처리를 이어간다.

[Outbox 처리 서비스](../payment/infra/payment-infra/src/main/java/com/memecommerce/payment/infra/service/PaymentOutboxProcessorServiceImplV1.java) · [선점 조건](../payment/infra/payment-infra/src/main/java/com/memecommerce/payment/infra/repository/PaymentOutboxDdbAdapterV1.java) · [재전달 테스트 범위](../payment/docs/burst-order-payment-local-tests.md)

### 8.9 상품명 검색과 자연어 추천

상품명 검색은 정확 이름 인덱스와 `TITLE` 벡터 후보를 합쳐 문자 n-gram과 자카드 유사도로 제목 일치를 확인한다. 자연어 추천은 `RECOMMENDATION` 문서에서 용도와 의미가 맞는 후보를 찾아, 제목에 질의 단어가 없어도 적절한 상품이 포함될 수 있다.

후보는 최신 카탈로그의 공개·노출 상태와 가격·옵션 조건을 통과해야 결과에 들어가며, 통과한 상품에 부스트와 광고 표시를 적용한다. 벡터 인덱스에 남은 차단 상품도 이 검증에서 제외된다. 색인 지연으로 후보에 빠진 상품은 후속 검증에서 찾을 수 없지만, 상품명 검색은 정확 이름 인덱스로도 후보를 찾는다.

[상품명 검색 구현](../commerce-catalog/app/commerce-catalog-search-app/src/main/java/com/memecommerce/commerce/catalog/app/search/SearchCommerceCatalogApplicationServiceImplV1.java) · [추천 검색 구현](../commerce-catalog/app/commerce-catalog-search-app/src/main/java/com/memecommerce/commerce/catalog/app/search/SearchRecommendedCommerceCatalogPageApplicationServiceImplV1.java) · [벡터 검색 설계](../commerce-catalog/docs/catalog-vector-search-design.md)

### 8.10 이모지 폭주 처리의 관측 범위

이모지 폭주 부하 테스트는 300초 안에 최종 상태를 확인하지 못한 건을 미확인으로 집계한다. 대기 상태나 일시적인 조회 404·500은 그 시점의 관측값이다. 같은 접수 ID와 멱등 키로 다시 조회한 뒤 주문 ID가 확인되면 주문 상세를 대조한다.

실험의 완료 조건은 주문 행 확인까지다. 결제까지 검증하려면 PG 승인, 내부 결제 기록, 주문 `PAID` 반영 시점을 나눠 관측하고 중복 승인과 실패 복구도 살펴야 한다. 같은 실제 발송률과 관측 기한에서 결제 완료율과 전체 지연을 비교할 수 있다.

[부하 측정의 완료 기준](../order/docs/burst-emoji-item-order-comparison.md#측정-단계와-판정) · [Burst 결제 승인](../payment/docs/burst-payment-process.md)

### 8.11 타임세일 종료와 처리 경로 유지

타임세일은 서버 접수 시각으로 신규 요청을 판단한다. Burst 상품 큐 메시지에 접수 시각과 캠페인 ID를 담아 소비 단계의 판매 조건 판단에도 사용한다. 행사 종료 후 신규 접수를 막고, 행사 중 받은 주문은 드레이닝 단계에서 계속 처리한다.

Dispatcher는 사용자와 멱등 키로 접수 원장을 찾아 기록된 Burst 상태 경로를 사용한다. 주문 ID가 확인되면 원장에 연결하고, 결제 역시 원장 기록이나 주문의 저장 범위를 확인해 라우팅한다. 같은 키로 다른 본문이 들어오면 충돌로 처리한다.

[타임세일 Dispatcher](../infra/runtime/time-sale/runtime.py) · [행사 상태 전이](../infra/runtime/time-sale/lifecycle.py) · [Burst 상품 소비 구현](../order/app/order-burst-prepare-app/src/main/java/com/memecommerce/order/app/burst/prepare/BurstPrepareProductOrderApplicationServiceImplV1.java)

### 8.12 검색 노출 정책의 소유권

Product는 상품 원본을 관리하고 CommerceCatalog는 `searchable`과 `searchBoostScore` 같은 노출 정책을 관리한다. 두 경로가 같은 필드를 쓰면 관리자가 상품을 숨긴 뒤 늦게 도착한 상품 이벤트가 이전 노출 값을 다시 쓸 수 있다.

원본 이벤트가 이름이나 가격을 갱신할 때는 기존 노출 정책을 보존한다. 관리자 차단은 별도의 조건부 갱신으로 처리하고 감사 정보를 남긴다. 검색 결과를 조립할 때도 최신 노출 상태를 검사해 색인에 남은 차단 상품을 제외한다.

[카탈로그 API](../commerce-catalog/docs/commerce-catalog-api-documentation.md) · [노출 차단 저장 구현](../commerce-catalog/infra/commerce-catalog-infra/src/main/java/com/memecommerce/commerce/catalog/infra/repository/CommerceCatalogModerationDdbAdapterV1.java) · [정책 이관 기록](backend-interview-star-stories.md)

### 8.13 SPA 직접 진입과 배포 캐시

SPA 내부 이동은 React Router가 처리한다. 상세 URL로 직접 접속하면 CloudFront가 S3 원본에 해당 경로의 객체를 요청할 수 있다. S3에는 그 경로의 HTML이 없으므로 운영 배포에서 원본 403·404를 `/index.html`로 매핑한다. Origin Path `/prod`가 적용돼 S3의 `prod/index.html`을 읽고, React Router가 브라우저 주소의 원래 경로를 해석한다.

해시가 붙은 정적 자산에는 장기 캐시를 적용하고 `index.html`에는 `no-store`를 설정한다. SPA 오류 매핑의 최소 TTL은 0이며 배포 대상 경로를 무효화한다. 누락된 JS 요청도 HTTP 200과 HTML을 받을 수 있어 상세 URL과 JS URL을 검증할 때 상태 코드와 `Content-Type`을 함께 확인한다.

[운영 프론트 배포 워크플로](../../multi-module-project-front/.github/workflows/deploy-prod-frontend.yml) · [React Router 설정](../../multi-module-project-front/prod-frontend/src/App.tsx)
