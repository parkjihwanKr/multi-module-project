# Anthropic 최초 이용 목적만 제출한다. 계약 동의나 모델 구독은 실행하지 않는다.
function Submit-ChatbotModelAccessUseCase {
  param([Parameter(Mandatory)][string]$Path)
  if (-not (Test-Path -LiteralPath $Path -PathType Leaf)) { throw "이용 목적 JSON 파일이 없습니다: $Path" }
  $form = [IO.File]::ReadAllText((Resolve-Path -LiteralPath $Path).Path, [Text.Encoding]::UTF8) | ConvertFrom-Json -ErrorAction Stop
  $limits = @{ companyName = 128; companyWebsite = 128; intendedUsers = 1; industryOption = 128; otherIndustryOption = 128; useCases = 8192 }
  $payload = [ordered]@{}
  foreach ($key in $limits.Keys) {
    $property = if ($null -ne $form) { $form.PSObject.Properties[$key] } else { $null }
    if ($null -eq $property -or $property.Value -isnot [string]) { throw "이용 목적의 $key 필드를 문자열로 입력하세요." }
    $value = $property.Value.Trim()
    if (($key -ne 'otherIndustryOption' -and [string]::IsNullOrWhiteSpace($value)) -or $value.Length -gt $limits[$key]) {
      throw "이용 목적의 $key 값이 비어 있거나 길이 제한을 초과했습니다. 실제 정보를 입력하세요."
    }
    $payload[$key] = $value
  }
  if ($payload.intendedUsers -notin @('0', '1', '2')) { throw 'intendedUsers는 내부=0, 외부=1, 내부와 외부=2 중 문자열로 입력하세요.' }
  $website = $null
  if (-not [Uri]::TryCreate($payload.companyWebsite, [UriKind]::Absolute, [ref]$website) -or $website.Scheme -notin @('http', 'https') -or [string]::IsNullOrWhiteSpace($website.Host)) {
    throw 'companyWebsite에는 실제 서비스 또는 프로젝트의 http/https URL을 입력하세요.'
  }
  $json = $payload | ConvertTo-Json -Compress
  if ([Text.Encoding]::UTF8.GetByteCount($json) -gt 16384) { throw '이용 목적 JSON은 UTF-8 기준 16384바이트 이하여야 합니다.' }
  # fileb://로 CLI 설정과 관계없이 UTF-8 원문을 blob으로 전달한다.
  $temporaryFile = [IO.Path]::GetTempFileName()
  try {
    [IO.File]::WriteAllText($temporaryFile, $json, [Text.UTF8Encoding]::new($false))
    try {
      Invoke-ChatbotAws -Arguments @('bedrock', 'put-use-case-for-model-access', '--form-data', "fileb://$temporaryFile") | Out-Null
    } catch {
      throw "Anthropic 이용 목적 제출에 실패했습니다. 실행 주체의 bedrock:PutUseCaseForModelAccess 권한과 AWS CLI 지원 여부를 확인하세요. 제출 완료로 처리하지 않습니다. 원인: $($_.Exception.Message)"
    }
  } finally {
    Remove-Item -LiteralPath $temporaryFile -Force -ErrorAction SilentlyContinue
  }
  Write-Host 'Anthropic 최초 이용 목적 제출 완료. 이는 계정 공통 제출이며 Sonnet 5 접근 승인·계약 완료를 보장하지 않습니다.'
}
