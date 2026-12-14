import {spawn,spawnSync} from 'node:child_process';
import {join} from 'node:path';

const windows=process.platform==='win32';

/** Exibe uma mensagem útil antes de iniciar Maven quando o JDK é antigo ou ausente. */
export function conferirJava(minimo=21){
  const home=process.env.JAVA_HOME;
  const java=home?join(home,'bin',windows?'java.exe':'java'):'java';
  const javac=home?join(home,'bin',windows?'javac.exe':'javac'):'javac';
  const r=spawnSync(java,['-version'],{encoding:'utf8'});
  const output=[r.stderr,r.stdout].filter(Boolean).join('\n');
  const match=output.match(/version\s+"(\d+)(?:\.(\d+))?/);
  const major=match?(match[1]==='1'?Number(match[2]):Number(match[1])):null;
  const compiler=spawnSync(javac,['-version'],{encoding:'utf8'});
  if(r.status===0 && major!==null && major>=minimo && compiler.status===0)return;
  console.error('\nNão foi possível iniciar o Banco Escola com o Java atual.');
  if(major===null)console.error('Java não encontrado ou versão não reconhecida:',java);
  else if(major<minimo)console.error('Foi encontrado Java '+major+', mas o projeto precisa de JDK '+minimo+' ou superior.');
  else console.error('Java '+major+' encontrado, mas o compilador javac não está disponível.');
  console.error('Instale o JDK '+minimo+': winget install --id EclipseAdoptium.Temurin.'+minimo+'.JDK -e');
  console.error('Feche e abra o terminal. Se necessário, atualize JAVA_HOME e PATH.');
  process.exit(1);
}

/** Executa o Maven Wrapper versionado, sem depender de uma instalação global. */
export function rodarMaven(api,objetivos,env){
  const comando=windows
    ?'.\\mvnw.cmd '+objetivos.join(' ')
    :'./mvnw';
  const args=windows?[]:objetivos;
  const child=spawn(comando,args,{cwd:api,env,stdio:'inherit',shell:windows});
  child.on('error',error=>{
    console.error('Falha ao iniciar o Maven Wrapper:',error.message);
    process.exitCode=1;
  });
  return child;
}

/** Usa a mesma porta configurada no docker-compose sem alterar URLs fornecidas. */
export function urlBanco(){
  if(process.env.DATABASE_JDBC_URL)return process.env.DATABASE_JDBC_URL;
  const port=process.env.POSTGRES_PORT||'5432';
  if(!/^\d+$/.test(port)||Number(port)<1||Number(port)>65535){
    throw new Error('POSTGRES_PORT inválida: use um número entre 1 e 65535.');
  }
  return 'jdbc:postgresql://127.0.0.1:'+port+'/banco_escola';
}
