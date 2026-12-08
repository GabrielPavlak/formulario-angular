# Recria dados de DEMONSTRACAO mantendo um backup do H2 anterior.
# Uso: execute na raiz do repositorio: powershell -ExecutionPolicy Bypass -File .\scripts\ativar-cenario-gabriel.ps1
$ErrorActionPreference = 'Stop'
$db = Join-Path $PSScriptRoot '..\quarkus-backend\data\banco-escola.mv.db'
if (-not (Test-Path -LiteralPath $db)) {
  Write-Host 'Nao ha banco H2 anterior. O cenario Gabriel sera criado na primeira execucao do Quarkus.'
  exit 0
}
$backup = Join-Path (Split-Path -Parent $db) ('banco-escola-backup-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '.mv.db')
try {
  Move-Item -LiteralPath $db -Destination $backup -ErrorAction Stop
} catch {
  Write-Error 'Nao foi possivel preservar o arquivo H2. Feche o Quarkus (Ctrl+C) antes de tentar novamente.'
  exit 1
}
Write-Host ('Backup preservado em: ' + $backup)
Write-Host 'Agora execute npm run backend e npm start, em terminais separados, para ativar o cenario Gabriel.'
