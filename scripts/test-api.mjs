import {randomBytes} from 'node:crypto';
import {mkdtempSync,writeFileSync,rmSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {dirname,join,resolve} from 'node:path';
import {fileURLToPath} from 'node:url';
import {conferirJava,rodarMaven,urlBanco} from './ambiente.mjs';

const api=join(resolve(dirname(fileURLToPath(import.meta.url)),'..'),'api');
conferirJava();
const folder=mkdtempSync(join(tmpdir(),'banco-escola-test-'));
const secret=process.env.JWT_SECRET||randomBytes(40).toString('hex');
const jwk=join(folder,'key.jwk');
writeFileSync(jwk,JSON.stringify({kty:'oct',k:Buffer.from(secret).toString('base64url'),alg:'HS256'}),{mode:0o600});
const env={...process.env,DATABASE_JDBC_URL:urlBanco(),JWT_SECRET:secret,JWT_JWK_LOCATION:jwk,DEMO_SEED:'false'};
const cp=rodarMaven(api,['clean','verify'],env);
cp.on('error',error=>{
  console.error('Falha ao executar Maven Wrapper:',error.message);
  rmSync(folder,{force:true,recursive:true});
  process.exitCode=1;
});
cp.on('exit',code=>{
  rmSync(folder,{force:true,recursive:true});
  process.exitCode=code??1;
});
