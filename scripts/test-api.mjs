import {randomBytes} from 'node:crypto';
import {mkdtempSync,writeFileSync,rmSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {spawn} from 'node:child_process';

const folder=mkdtempSync(join(tmpdir(),'banco-escola-test-'));
const secret=process.env.JWT_SECRET||randomBytes(40).toString('hex');
const jwk=join(folder,'key.jwk');
writeFileSync(jwk,JSON.stringify({kty:'oct',k:Buffer.from(secret).toString('base64url'),alg:'HS256'}),{mode:0o600});
const env={...process.env,JWT_SECRET:secret,JWT_JWK_LOCATION:jwk,DEMO_SEED:'false'};
const command=process.platform==='win32'?'mvn.cmd':'mvn';
const cp=spawn(command,['-f','api/pom.xml','clean','verify'],{
  env,stdio:'inherit',shell:process.platform==='win32'
});
cp.on('error',error=>{
  console.error('Falha ao executar Maven:',error.message);
  rmSync(folder,{force:true,recursive:true});
  process.exitCode=1;
});
cp.on('exit',code=>{
  rmSync(folder,{force:true,recursive:true});
  process.exitCode=code??1;
});
