# deploy-chatbot.ps1에서 로드하는 배포 후 검증 함수. 로드만으로 AWS를 변경하지 않는다.
function Test-ChatbotGuideFiles {
  param([string]$GuideDirectory)
  $documents = @(Get-ChildItem -LiteralPath $GuideDirectory -Filter '*.txt' -File -Recurse)
  if ($documents.Count -eq 0) { throw "안내 원문이 없습니다: $GuideDirectory" }
  foreach ($document in $documents) {
    $metadataPath = $document.FullName + '.metadata.json'
    if (-not (Test-Path -LiteralPath $metadataPath -PathType Leaf)) {
      throw "안내 문서의 출처 메타데이터가 없습니다: $metadataPath"
    }
    $metadata = [IO.File]::ReadAllText($metadataPath, [Text.Encoding]::UTF8) | ConvertFrom-Json
    if ([string]::IsNullOrWhiteSpace($metadata.metadataAttributes.title)) {
      throw "안내 메타데이터의 title이 비어 있습니다: $metadataPath"
    }
  }
}

function Wait-ChatbotGuideIngestion {
  param([string]$KnowledgeBaseId, [string]$DataSourceId, [string]$JobId, [DateTime]$Deadline)
  while ([DateTime]::UtcNow -lt $Deadline) {
    $result = Get-ChatbotOptionalAwsJson -Arguments @(
      'bedrock-agent', 'get-ingestion-job', '--knowledge-base-id', $KnowledgeBaseId,
      '--data-source-id', $DataSourceId, '--ingestion-job-id', $JobId)
    $job = $result.ingestionJob
    if ($job.status -eq 'COMPLETE') {
      if ($job.statistics.numberOfDocumentsFailed -gt 0) {
        throw "안내 KB 일부 문서 색인 실패: job=$JobId, $($job | ConvertTo-Json -Depth 10 -Compress)"
      }
      Write-Host "안내 KB 동기화 완료: job=$JobId"
      return
    }
    if ($job.status -in @('FAILED', 'STOPPED', 'STOPPING')) {
      throw "안내 KB 동기화 실패: job=$JobId, $($job | ConvertTo-Json -Depth 10 -Compress)"
    }
    Start-Sleep -Seconds 5
  }
  throw "안내 KB 동기화 대기 시간이 초과되었습니다: job=$JobId. 스택을 다시 배포하지 말고 -VerifyOnly로 재검증하세요."
}

function Sync-ChatbotGuideDocuments {
  param([hashtable]$Outputs, [string]$GuideDirectory, [int]$TimeoutSeconds)
  Test-ChatbotGuideFiles -GuideDirectory $GuideDirectory
  $knowledgeBaseId = $Outputs.GuideKnowledgeBaseId
  $dataSourceId = $Outputs.GuideDataSourceId
  $deadline = [DateTime]::UtcNow.AddSeconds($TimeoutSeconds)

  # 1) 원문과 출처를 함께 올린다. 기존 S3 문서는 삭제하지 않는다.
  Invoke-ChatbotAws -Arguments @('s3', 'cp', $GuideDirectory,
    "s3://$($Outputs.DocumentBucket)/guides/", '--recursive', '--exclude', '*',
    '--include', '*.txt', '--include', '*.txt.metadata.json', '--only-show-errors') | Out-Host

  # 2) 스케줄 동기화와 경합하면 기다린 뒤 새 작업으로 이번 업로드를 반영한다.
  for ($attempt = 0; $attempt -lt 3; $attempt++) {
    $jobs = Get-ChatbotOptionalAwsJson -Arguments @('bedrock-agent', 'list-ingestion-jobs',
      '--knowledge-base-id', $knowledgeBaseId, '--data-source-id', $dataSourceId,
      '--sort-by', 'attribute=STARTED_AT,order=DESCENDING', '--max-results', '10')
    foreach ($active in @($jobs.ingestionJobSummaries | Where-Object { $_.status -in @('STARTING', 'IN_PROGRESS', 'STOPPING') })) {
      Wait-ChatbotGuideIngestion $knowledgeBaseId $dataSourceId $active.ingestionJobId $deadline
    }
    $started = Get-ChatbotOptionalAwsJson -Arguments @('bedrock-agent', 'start-ingestion-job',
      '--knowledge-base-id', $knowledgeBaseId, '--data-source-id', $dataSourceId) -MissingPattern '\(ConflictException\)'
    if ($null -ne $started) {
      Wait-ChatbotGuideIngestion $knowledgeBaseId $dataSourceId $started.ingestionJob.ingestionJobId $deadline
      return
    }
  }
  throw '안내 KB 동기화가 다른 작업과 계속 경합합니다. 기존 작업 완료 후 -VerifyOnly로 재검증하세요.'
}

function Test-ChatbotSupportResponse {
  param($Response, [switch]$LoginQuestion)
  $diagnostic = $Response | ConvertTo-Json -Depth 8 -Compress
  foreach ($field in @('ok', 'data')) {
    if ($null -eq $Response -or $null -eq $Response.PSObject.Properties[$field]) {
      throw "고객센터 응답 검증 실패: $diagnostic"
    }
  }
  foreach ($field in @('answer', 'kind', 'sources')) {
    if ($null -eq $Response.data -or $null -eq $Response.data.PSObject.Properties[$field]) {
      throw "고객센터 응답 검증 실패: $diagnostic"
    }
  }
  $sources = @($Response.data.sources | Where-Object { -not [string]::IsNullOrWhiteSpace([string]$_) })
  if (-not $Response.ok -or $Response.data.kind -ne 'GUIDE' -or
      [string]::IsNullOrWhiteSpace($Response.data.answer) -or $sources.Count -eq 0) {
    throw "고객센터 응답 검증 실패: $diagnostic"
  }
  if ($LoginQuestion -and ($Response.data.answer -notmatch '로그인' -or
      $Response.data.answer -notmatch '(?i)(/login|Kakao|카카오)')) {
    throw "고객센터 로그인 안내 검증 실패: $diagnostic"
  }
}

function Test-ChatbotSupportEndpoint {
  param([string]$Endpoint, [string]$KnowledgeBaseId, [string]$EnvironmentName)
  if ($Endpoint -notmatch '^https://[a-z0-9]+\.execute-api\.[a-z0-9-]+\.amazonaws\.com(?:\.cn)?$') {
    throw '배포된 고객센터 API 주소가 유효하지 않습니다.'
  }
  foreach ($question in @('로그인은 어떻게 하나요?', '로그인 어떻게 할 수 있나요?', '로그인은 어떻게 할 수 있을까요?')) {
    $body = [Text.Encoding]::UTF8.GetBytes((@{ message = $question; mode = 'GUIDE' } | ConvertTo-Json -Compress))
    try {
      $response = Invoke-RestMethod -Method Post -Uri "$Endpoint/support/messages" -ContentType 'application/json; charset=utf-8' -Body $body -TimeoutSec 45
      Test-ChatbotSupportResponse -Response $response -LoginQuestion
    } catch {
      $detail = $_.Exception.Message
      if ($null -ne $_.ErrorDetails -and -not [string]::IsNullOrWhiteSpace($_.ErrorDetails.Message)) { $detail += " / $($_.ErrorDetails.Message)" }
      throw "고객센터 호출 검증 실패: $detail / 안내 KB=$KnowledgeBaseId, 로그=/aws/lambda/message-chatbot-adapters-$EnvironmentName. 모델 상태가 AVAILABLE이어도 실제 호출은 거부될 수 있습니다. Lambda 원인 로그에서 'not available for this account'가 확인되면 해당 모델의 계정 접근 제한을 AWS 지원 또는 영업 담당자에게 확인하세요."
    }
  }
  Write-Host '고객센터 실제 호출 검증 완료: 로그인 질문 3건의 로그인 절차와 문서 출처를 확인했습니다.'
}

function Test-ChatbotExistingGeneration {
  param([string]$TargetStack, [string]$ModelId, [string]$ModelArn, [string]$EnvironmentName)
  $stack = Get-ChatbotOptionalAwsJson -Arguments @('cloudformation', 'describe-stacks', '--stack-name', $TargetStack) -MissingPattern '\(ValidationError\)[\s\S]*Stack with id [\s\S]* does not exist'
  if ($null -eq $stack) { return }
  $parameters = @{}
  foreach ($item in $stack.Stacks[0].Parameters) { $parameters[$item.ParameterKey] = [string]$item.ParameterValue }
  # 기존 모델을 유지하는 재배포에서는 실행 역할의 실제 호출부터 검증한다.
  if ($parameters['GenerationModelId'] -ne $ModelId -or $parameters['GenerationModelArn'] -ne $ModelArn) { return }
  $outputs = @{}
  foreach ($item in $stack.Stacks[0].Outputs) { $outputs[$item.OutputKey] = [string]$item.OutputValue }
  if (-not $outputs.ContainsKey('ApiEndpoint') -or -not $outputs.ContainsKey('GuideKnowledgeBaseId')) {
    throw '기존 스택의 고객센터 API 또는 안내 KB 출력이 없어 생성 사전 검증을 진행할 수 없습니다.'
  }
  Write-Host "기존 모델 실제 호출 사전 검증: $ModelId (빌드·업로드·스택 변경 전)"
  Test-ChatbotSupportEndpoint -Endpoint $outputs.ApiEndpoint.TrimEnd('/') -KnowledgeBaseId $outputs.GuideKnowledgeBaseId -EnvironmentName $EnvironmentName
}

function Invoke-ChatbotPostDeploymentVerification {
  param([string]$TargetStack, [string]$ProjectRoot, [string]$EnvironmentName, [int]$TimeoutSeconds = 600, [switch]$SkipGenerationCheck)
  # 1) 실제 배포 결과에서 KB·데이터 소스·버킷·API를 읽는다.
  $stack = Get-ChatbotOptionalAwsJson -Arguments @('cloudformation', 'describe-stacks', '--stack-name', $TargetStack)
  $outputs = @{}
  foreach ($item in $stack.Stacks[0].Outputs) { $outputs[$item.OutputKey] = [string]$item.OutputValue }
  foreach ($key in @('DocumentBucket', 'GuideKnowledgeBaseId', 'GuideDataSourceId', 'ApiEndpoint')) {
    if (-not $outputs.ContainsKey($key) -or [string]::IsNullOrWhiteSpace($outputs[$key])) {
      throw "스택 출력에 $key 설정이 없습니다: $TargetStack"
    }
  }
  $endpoint = $outputs.ApiEndpoint.TrimEnd('/')
  if ($endpoint -notmatch '^https://[a-z0-9]+\.execute-api\.[a-z0-9-]+\.amazonaws\.com(?:\.cn)?$') {
    throw '배포된 고객센터 API 주소가 유효하지 않습니다.'
  }

  # 2) 문서 동기화 완료 후 검색 가능한 원문과 title을 확인한다.
  Sync-ChatbotGuideDocuments -Outputs $outputs -GuideDirectory (Join-Path $ProjectRoot 'chatbot/knowledge/guides') -TimeoutSeconds $TimeoutSeconds
  $directory = Join-Path $ProjectRoot ('build/chatbot-verification/' + [Guid]::NewGuid().ToString('N'))
  [IO.Directory]::CreateDirectory($directory) | Out-Null
  $queryPath = Join-Path $directory 'query.json'
  [IO.File]::WriteAllText($queryPath, (@{ text = '로그인하는 방법' } | ConvertTo-Json -Compress), [Text.UTF8Encoding]::new($false))
  try {
    $retrieval = Get-ChatbotOptionalAwsJson -Arguments @('bedrock-agent-runtime', 'retrieve',
      '--knowledge-base-id', $outputs.GuideKnowledgeBaseId, '--retrieval-query', "file://$queryPath")
  } catch {
    if ($_.Exception.Message -match 'AccessDeniedException') {
      throw "안내 KB 검색 검증 권한이 없습니다. 배포 실행 주체에 안내 KB($($outputs.GuideKnowledgeBaseId))의 bedrock:Retrieve 권한이 필요합니다. infra/cfn/gitaction/cfn.yml을 관리하는 IAM 스택에 변경을 반영한 뒤 .\scripts\deploy-chatbot.ps1 -DeployEnv $EnvironmentName -StackName $TargetStack -VerifyOnly 명령에 기존 Region/Profile을 함께 지정하여 재검증하세요. 챗봇 스택 재배포는 필요하지 않습니다. 원인: $($_.Exception.Message)"
    }
    throw
  }
  $references = @($retrieval.retrievalResults | Where-Object { $null -ne $_ })
  if ($references.Count -eq 0) { throw '안내 KB 동기화 후에도 로그인 문서를 검색하지 못했습니다. 데이터 소스와 벡터 색인을 확인하세요.' }
  $titled = @($references | Where-Object {
    $null -ne $_.PSObject.Properties['metadata'] -and $null -ne $_.metadata -and
    $null -ne $_.metadata.PSObject.Properties['title'] -and -not [string]::IsNullOrWhiteSpace([string]$_.metadata.title)
  })
  if ($titled.Count -eq 0) { throw '안내 문서는 검색되지만 title 출처 메타데이터가 없습니다. 원문과 metadata.json의 파일명을 확인하세요.' }
  Write-Host "안내 문서 검색 검증 완료: $($references.Count)건"

  if ($SkipGenerationCheck) {
    Write-Warning '인프라·안내 KB 검색 검증만 완료했습니다. 답변 생성은 검증하지 않았습니다. 모델 접근 승인 후 같은 Region/Profile로 deploy-chatbot.ps1 -VerifyOnly를 실행하세요.'
    return
  }

  # 3) 모델 접근 오류와 근거 없는 정상 응답을 실제 응답으로 구분한다.
  Test-ChatbotSupportEndpoint -Endpoint $endpoint -KnowledgeBaseId $outputs.GuideKnowledgeBaseId -EnvironmentName $EnvironmentName
}
