# AWS와 HTTP를 모의하여 배포 후 검증의 실행 순서와 실패 처리를 확인한다.
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
. (Join-Path $PSScriptRoot 'post-deploy.ps1')
$script:assertions = 0
function Assert-Check {
  param([bool]$Condition, [string]$Message)
  if (-not $Condition) { throw "검증 실패: $Message" }
  $script:assertions++
}
function Assert-Fails {
  param([scriptblock]$Action, [string]$Message)
  $failure = $null
  try { & $Action } catch { $failure = $_.Exception.Message }
  Assert-Check ($null -ne $failure -and $failure.Contains($Message)) "예상 실패 '$Message', 실제 '$failure'"
}
function Reset-Scenario {
  param([string]$Scenario)
  $script:scenario = $Scenario
  $script:calls = [System.Collections.Generic.List[string]]::new()
  $script:starts = 0
  $script:httpCalls = 0
  $script:questions = [System.Collections.Generic.List[string]]::new()
}
function Invoke-ChatbotAws {
  param([string[]]$Arguments)
  $script:calls.Add('upload')
  Assert-Check ($Arguments[0] -eq 's3' -and $Arguments[1] -eq 'cp') '원문 업로드'
  Assert-Check ($Arguments -contains '*.txt.metadata.json') '출처 메타데이터 동반 업로드'
  Assert-Check (-not ($Arguments -contains '--delete')) '기존 S3 문서 보존'
}
function Get-ChatbotOptionalAwsJson {
  param([string[]]$Arguments, [string]$MissingPattern = '(?!)')
  $operation = $Arguments[1]
  $script:calls.Add($operation)
  switch ($operation) {
    'describe-stacks' {
      return [pscustomobject]@{ Stacks = @([pscustomobject]@{ Outputs = @(
        [pscustomobject]@{ OutputKey = 'DocumentBucket'; OutputValue = 'guide-bucket' },
        [pscustomobject]@{ OutputKey = 'GuideKnowledgeBaseId'; OutputValue = 'GUIDE12345' },
        [pscustomobject]@{ OutputKey = 'GuideDataSourceId'; OutputValue = 'SOURCE1234' },
        [pscustomobject]@{ OutputKey = 'ApiEndpoint'; OutputValue = 'https://abc123.execute-api.ap-northeast-2.amazonaws.com' }
      ) }) }
    }
    'list-ingestion-jobs' {
      $active = @()
      if ($script:scenario -eq 'conflict' -and $script:starts -eq 1) {
        $active = @([pscustomobject]@{ status = 'IN_PROGRESS'; ingestionJobId = 'existing-job' })
      }
      return [pscustomobject]@{ ingestionJobSummaries = $active }
    }
    'start-ingestion-job' {
      $script:starts++
      if ($script:scenario -eq 'conflict' -and $script:starts -eq 1) {
        Assert-Check ('(ConflictException)' -match $MissingPattern) '동기화 경합 판별'
        return $null
      }
      return [pscustomobject]@{ ingestionJob = [pscustomobject]@{ ingestionJobId = 'new-job' } }
    }
    'get-ingestion-job' {
      $status = 'COMPLETE'
      $failedCount = 0
      if ($script:scenario -eq 'ingestion-failed') { $status = 'FAILED' }
      if ($script:scenario -eq 'partial-failure') { $failedCount = 1 }
      return [pscustomobject]@{ ingestionJob = [pscustomobject]@{
        status = $status; failureReasons = @('mock ingestion failure'); statistics = [pscustomobject]@{ numberOfDocumentsFailed = $failedCount }
      } }
    }
    'retrieve' {
      if ($script:scenario -eq 'retrieve-denied') { throw 'AccessDeniedException: bedrock:Retrieve' }
      if ($script:scenario -eq 'retrieve-unavailable') { throw 'ServiceUnavailableException' }
      $results = @([pscustomobject]@{ metadata = [pscustomobject]@{ title = '쇼핑몰 기본 이용 안내' } })
      if ($script:scenario -eq 'no-document') { $results = @() }
      if ($script:scenario -eq 'no-title') { $results = @([pscustomobject]@{ metadata = [pscustomobject]@{} }) }
      return [pscustomobject]@{ retrievalResults = $results }
    }
    default { throw "예상하지 못한 AWS 호출: $operation" }
  }
}
function Invoke-RestMethod {
  param($Method, $Uri, $ContentType, $Body, $TimeoutSec)
  $script:calls.Add('http')
  $script:httpCalls++
  Assert-Check ($Uri -eq 'https://abc123.execute-api.ap-northeast-2.amazonaws.com/support/messages') '실제 스택 API 사용'
  $request = [Text.Encoding]::UTF8.GetString($Body) | ConvertFrom-Json
  Assert-Check ($request.mode -eq 'GUIDE' -and $request.message.Contains('로그인')) '한글 UTF-8 질문 보존'
  $script:questions.Add($request.message)
  $sources = @('쇼핑몰 기본 이용 안내')
  if ($script:scenario -eq 'no-citation') { $sources = @() }
  $answer = if ($script:scenario -eq 'unrelated-answer') { '관련 안내를 찾지 못했습니다.' } else { '카카오로 로그인해 주세요.' }
  return [pscustomobject]@{ ok = $true; data = [pscustomobject]@{ answer = $answer; kind = 'GUIDE'; sources = $sources } }
}
function Run-Verification {
  Invoke-ChatbotPostDeploymentVerification -TargetStack 'test-stack' -ProjectRoot $projectRoot -EnvironmentName 'dev' -TimeoutSeconds 30
}

Reset-Scenario 'success'
Run-Verification
Assert-Check ($script:httpCalls -eq 3) '로그인 질문 세 가지 변형 호출'
Assert-Check ($script:questions.Contains('로그인은 어떻게 하나요?')) '실패 보고된 질문을 그대로 재검증'
Assert-Check ($script:calls.IndexOf('upload') -lt $script:calls.IndexOf('start-ingestion-job')) '업로드 후 동기화'
Assert-Check ($script:calls.IndexOf('get-ingestion-job') -lt $script:calls.IndexOf('retrieve')) '동기화 완료 후 검색'
Assert-Check ($script:calls.IndexOf('retrieve') -lt $script:calls.IndexOf('http')) '문서 검색 후 생성 검증'

Reset-Scenario 'success'
Invoke-ChatbotPostDeploymentVerification -TargetStack 'test-stack' -ProjectRoot $projectRoot -EnvironmentName 'dev' -TimeoutSeconds 30 -SkipGenerationCheck
Assert-Check ($script:httpCalls -eq 0) '선배포에서 모델 생성 API 호출 생략'
Assert-Check ($script:calls.Contains('retrieve')) '선배포에서도 실제 KB 검색 검증 유지'
Assert-Check ($script:starts -eq 1) '선배포에서도 안내 문서 동기화 유지'
Reset-Scenario 'no-document'
Assert-Fails { Invoke-ChatbotPostDeploymentVerification -TargetStack 'test-stack' -ProjectRoot $projectRoot -EnvironmentName 'dev' -TimeoutSeconds 30 -SkipGenerationCheck } '로그인 문서를 검색하지 못했습니다'

Reset-Scenario 'conflict'
Run-Verification
Assert-Check ($script:starts -eq 2) '진행 중 작업 종료 후 새 동기화'
Assert-Check ($script:calls.FindAll([Predicate[string]]{ param($call) $call -eq 'get-ingestion-job' }).Count -eq 2) '기존 작업과 새 작업 모두 대기'

foreach ($case in @(
  @('ingestion-failed', '안내 KB 동기화 실패'),
  @('partial-failure', '일부 문서 색인 실패'),
  @('retrieve-denied', '-VerifyOnly'),
  @('retrieve-unavailable', 'ServiceUnavailableException'),
  @('no-document', '로그인 문서를 검색하지 못했습니다'),
  @('no-title', 'title 출처 메타데이터가 없습니다'),
  @('no-citation', '고객센터 응답 검증 실패'),
  @('unrelated-answer', '고객센터 로그인 안내 검증 실패')
)) {
  Reset-Scenario $case[0]
  Assert-Fails { Run-Verification } $case[1]
  if ($case[0] -notin @('no-citation', 'unrelated-answer')) { Assert-Check ($script:httpCalls -eq 0) '준비 실패 시 모델 호출 중단' }
}
Reset-Scenario 'timeout'
Assert-Fails { Wait-ChatbotGuideIngestion 'guide' 'source' 'job' ([DateTime]::UtcNow.AddSeconds(-1)) } '대기 시간이 초과'
Assert-Check ($script:calls.Count -eq 0) '시간 초과 후 AWS 재호출 중단'
Assert-Fails { Test-ChatbotSupportResponse ([pscustomobject]@{ ok = $false; error = 'CHATBOT-GUIDE-FAILED' }) } 'CHATBOT-GUIDE-FAILED'
Assert-Fails { Test-ChatbotSupportResponse ([pscustomobject]@{ ok = $true; data = [pscustomobject]@{ answer = '안내'; kind = 'GUIDE'; sources = $null } }) } '응답 검증 실패'
Write-Host "배포 후 검증 회귀 테스트 통과: $script:assertions assertions (AWS/HTTP 실제 호출 없음)"
