$ErrorActionPreference = 'Continue'
$root = 'E:\AAAmy\system-design\项目文件夹\fci-backend'
$logs = Join-Path $root 'logs'
New-Item -ItemType Directory -Force -Path $logs | Out-Null
$jars = @(
  'fci-gateway\target\fci-gateway.jar',
  'fci-auth\target\fci-auth.jar',
  'fci-employee\fci-employee-core\target\fci-employee.jar',
  'fci-art\fci-art-core\target\fci-art.jar',
  'fci-crm\fci-crm-core\target\fci-crm.jar',
  'fci-fin\fci-fin-core\target\fci-fin.jar',
  'fci-stk\fci-stk-core\target\fci-stk.jar',
  'fci-store\fci-store-core\target\fci-store.jar',
  'fci-pur\fci-pur-core\target\fci-pur.jar',
  'fci-omp\fci-omp-core\target\fci-omp.jar',
  'fci-oms\fci-oms-core\target\fci-oms.jar'
)
foreach ($j in $jars) {
  $full = Join-Path $root $j
  if (-not (Test-Path $full)) { Write-Host "MISSING $j"; continue }
  $name = [IO.Path]::GetFileNameWithoutExtension($full)
  Start-Process -FilePath 'java' -ArgumentList @('-jar', $full) -WorkingDirectory $root `
    -RedirectStandardOutput (Join-Path $logs "$name.out") `
    -RedirectStandardError (Join-Path $logs "$name.err") `
    -WindowStyle Hidden
  Write-Host "started $name"
}