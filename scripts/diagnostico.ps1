$ErrorActionPreference='Continue'
Write-Host '=== Banco Escola: diagnóstico Windows ==='
Write-Host ('Windows: '+[System.Environment]::OSVersion.VersionString)
foreach($cmd in @('java','javac','node','npm','git','gh','docker','psql')){
 Write-Host ('-- '+$cmd+' --')
 try {
  switch($cmd){
   'java' {& java -version}
   'javac' {& javac -version}
   'node' {& node -v}
   'npm' {& npm -v}
   'git' {& git --version; & git config user.name; & git config user.email}
   'gh' {& gh --version; & gh auth status}
   'docker' {& docker --version; & docker info --format '{{.ServerVersion}}'}
   'psql' {& psql --version}
  }
 }catch{ Write-Host ('Não disponível: '+$_.Exception.Message) }
}
$pgPort = 5432
if ($env:POSTGRES_PORT -match '^[0-9]+
 try{
  $busy=Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue
  if($busy){Write-Host ('Porta '+$port+': OCUPADA')}else{Write-Host ('Porta '+$port+': LIVRE')}
 }catch{Write-Host ('Porta '+$port+': não foi possível verificar')}
}
 -and [int]$env:POSTGRES_PORT -ge 1 -and [int]$env:POSTGRES_PORT -le 65535) {
 $pgPort = [int]$env:POSTGRES_PORT
}
Write-Host ('PostgreSQL configurado na porta externa: ' + $pgPort)
$wrapper = Join-Path $PSScriptRoot '..\api\mvnw.cmd'
Write-Host ('Maven Wrapper disponível: ' + (Test-Path -LiteralPath $wrapper))
foreach($port in @($pgPort,8080,4200)){
 try{
  $busy=Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue
  if($busy){Write-Host ('Porta '+$port+': OCUPADA')}else{Write-Host ('Porta '+$port+': LIVRE')}
 }catch{Write-Host ('Porta '+$port+': não foi possível verificar')}
}
