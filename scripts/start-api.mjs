import { randomBytes } from 'node:crypto';
import { existsSync, readFileSync, writeFileSync } from 'node:fs';
import { spawn } from 'node:child_process';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const root=resolve(dirname(fileURLToPath(import.meta.url)),'..');
const api=join(root,'api');
function valorLocal(filename,bytes=36){
  const path=join(api,filename);
  if(!existsSync(path))writeFileSync(path,randomBytes(bytes).toString('base64url'),{mode:0o600});
  return readFileSync(path,'utf8').trim();
}
const token=process.env.JWT_SECRET||valorLocal('.dev-jwt-secret',48);
const password=process.env.DEMO_PASSWORD||valorLocal('.dev-demo-password',12);
const jwkPath=join(api,'.dev-jwk.json');
writeFileSync(jwkPath,JSON.stringify({kty:'oct',k:Buffer.from(token,'utf8').toString('base64url'),alg:'HS256'}),{mode:0o600});
const env={...process.env,JWT_SECRET:token,JWT_JWK_LOCATION:jwkPath,DEMO_PASSWORD:password,DEMO_SEED:'true'};
console.log('Banco Escola — backend Quarkus e PostgreSQL');
console.log('Conta de demonstração: gabriel.demo@bancoescola.local');
console.log('Senha gerada localmente (não publicar):',password);
console.log('O banco PostgreSQL deve estar ativo na porta 5432.');
const mvn=process.platform==='win32'?'mvn.cmd':'mvn';
const child=spawn(mvn,['quarkus:dev'],{cwd:api,env,stdio:'inherit',shell:process.platform==='win32'});
child.on('error',(error)=>{console.error('Falha ao iniciar Maven:',error.message);process.exitCode=1;});
child.on('exit',code=>process.exitCode=code??1);
for(const signal of ['SIGINT','SIGTERM'])process.on(signal,()=>child.kill(signal));
