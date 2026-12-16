# 실제 AWS 제출 없이 입력 검증, UTF-8 blob 전달, 실패 및 임시 파일 정리를 검증한다.
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'model-access.ps1')
$script:checks = 0; $script:calls = 0; $script:deny = $false; $script:lastTemporaryFile = ''
function Assert-Access([bool]$Condition) {
  if (-not $Condition) { throw '이용 목적 제출 검증 실패' }
  $script:checks++
}
function Invoke-ChatbotAws {
  param([string[]]$Arguments)
  $script:calls++
  Assert-Access ($Arguments[0] -eq 'bedrock' -and $Arguments[1] -eq 'put-use-case-for-model-access')
  Assert-Access ($Arguments[2] -eq '--form-data' -and $Arguments[3].StartsWith('fileb://'))
  $script:lastTemporaryFile = $Arguments[3].Substring(8)
  $bytes = [IO.File]::ReadAllBytes($script:lastTemporaryFile)
  Assert-Access (-not ($bytes[0] -eq 239 -and $bytes[1] -eq 187 -and $bytes[2] -eq 191))
  $sent = [Text.Encoding]::UTF8.GetString($bytes) | ConvertFrom-Json
  Assert-Access ($sent.useCases -eq '한글 고객지원 안내')
  Assert-Access ($sent.companyName -eq '테스트 개발자')
  if ($script:deny) { throw 'AccessDeniedException' }
}
function Assert-AccessFailure([scriptblock]$Action, [string]$Expected) {
  $failure = ''
  try { & $Action } catch { $failure = $_.Exception.Message }
  Assert-Access (-not [string]::IsNullOrWhiteSpace($failure) -and $failure.Contains($Expected))
}
$path = [IO.Path]::GetTempFileName()
try {
  $form = @{ companyName = '테스트 개발자'; companyWebsite = 'https://example.com'; intendedUsers = '1'; industryOption = 'Other'; otherIndustryOption = 'Commerce'; useCases = '한글 고객지원 안내' }
  [IO.File]::WriteAllText($path, ($form | ConvertTo-Json), [Text.UTF8Encoding]::new($true))
  Submit-ChatbotModelAccessUseCase -Path $path
  Assert-Access ($script:calls -eq 1)
  Assert-Access (-not (Test-Path -LiteralPath $script:lastTemporaryFile))
  $script:deny = $true
  Assert-AccessFailure { Submit-ChatbotModelAccessUseCase -Path $path } 'PutUseCaseForModelAccess'
  Assert-Access (-not (Test-Path -LiteralPath $script:lastTemporaryFile))
  $script:deny = $false
  foreach ($case in @(
    @('companyName', '', 'companyName'),
    @('intendedUsers', '3', 'intendedUsers'),
    @('companyWebsite', 'not-a-url', 'companyWebsite'),
    @('useCases', ('가' * 8193), 'useCases')
  )) {
    $original = $form[$case[0]]
    $form[$case[0]] = $case[1]
    [IO.File]::WriteAllText($path, ($form | ConvertTo-Json), [Text.UTF8Encoding]::new($false))
    Assert-AccessFailure { Submit-ChatbotModelAccessUseCase -Path $path } $case[2]
    Assert-Access ($script:calls -eq 2)
    $form[$case[0]] = $original
  }
  [IO.File]::WriteAllText($path, '{bad json')
  Assert-AccessFailure { Submit-ChatbotModelAccessUseCase -Path $path } ''
  Assert-Access ($script:calls -eq 2)
} finally {
  Remove-Item -LiteralPath $path -Force
}
Write-Host "이용 목적 제출 테스트 통과: $script:checks assertions (AWS 실제 제출 없음)"
