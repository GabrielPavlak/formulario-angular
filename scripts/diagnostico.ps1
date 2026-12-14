$ErrorActionPreference='Continue'
Write-Host '=== Banco Escola: diagnóstico Windows ==='
Write-Host ('Windows: '+[System.Environment]::OSVersion.VersionString)
foreach($cmd in @('java','mvn','node','npm','git','gh','docker','psql')){
 Write-Host ('-- '+$cmd+' --')
 try {
  switch($cmd){
   'java' {& java -version}
   'mvn' {& mvn -v}
   'node' {& node -v}
   'npm' {& npm -v}
   'git' {& git --version; & git config user.name; & git config user.email}
   'gh' {& gh --version; & gh auth status}
   'docker' {& docker --version; & docker info --format '{{.ServerVersion}}'}
   'psql' {& psql --version}
  }
 }catch{ Write-Host ('Não disponível: '+$_.Exception.Message) }
}
foreach($port in @(5432,8080,4200)){
 try{
  $busy=Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue
  if($busy){Write-Host ('Porta '+$port+': OCUPADA')}else{Write-Host ('Porta '+$port+': LIVRE')}
 }catch{Write-Host ('Porta '+$port+': não foi possível verificar')}
}
