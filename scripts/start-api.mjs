import { randomBytes } from 'node:crypto';
import { existsSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { conferirJava, rodarMaven, urlBanco } from './ambiente.mjs';

const root=resolve(dirname(fileURLToPath(import.meta.url)),'..');
const api=join(root,'api');
conferirJava();
function valorLocal(filename,bytes=36){
  const path=join(api,filename);
  if(!existsSync(path))writeFileSync(path,randomBytes(bytes).toString('base64url'),{mode:0o600});
  return readFileSync(path,'utf8').trim();
}
const token=process.env.JWT_SECRET||valorLocal('.dev-jwt-secret',48);
const password=process.env.DEMO_PASSWORD||valorLocal('.dev-demo-password',12);
const jwkPath=join(api,'.dev-jwk.json');
writeFileSync(jwkPath,JSON.stringify({kty:'oct',k:Buffer.from(token,'utf8').toString('base64url'),alg:'HS256'}),{mode:0o600});
const banco=urlBanco();
const env={...process.env,DATABASE_JDBC_URL:banco,JWT_SECRET:token,JWT_JWK_LOCATION:jwkPath,DEMO_PASSWORD:password,DEMO_SEED:'true'};
console.log('Banco Escola — backend Quarkus e PostgreSQL');
console.log('Conta de demonstração: gabriel.demo@bancoescola.local');
console.log('Senha gerada localmente (não publicar):',password);
console.log('PostgreSQL esperado em:',banco,'(rode "docker compose up -d" antes)');
const child=rodarMaven(api,'quarkus:dev',env);
child.on('exit',code=>process.exitCode=code??1);
for(const signal of ['SIGINT','SIGTERM'])process.on(signal,()=>child.kill(signal));
