import test from 'node:test';
import assert from 'node:assert/strict';
import {urlBanco} from './ambiente.mjs';

function comAmbiente(values,fn){
 const old={DATABASE_JDBC_URL:process.env.DATABASE_JDBC_URL,POSTGRES_PORT:process.env.POSTGRES_PORT};
 try{
   delete process.env.DATABASE_JDBC_URL;
   delete process.env.POSTGRES_PORT;
   for(const [key,val] of Object.entries(values))process.env[key]=val;
   fn();
 }finally{
   for(const [key,val] of Object.entries(old)){
     if(val===undefined)delete process.env[key];
     else process.env[key]=val;
   }
 }
}
test('porta padrão do PostgreSQL é 5432',()=>comAmbiente({},()=>{
 assert.equal(urlBanco(),'jdbc:postgresql://127.0.0.1:5432/banco_escola');
}));
test('POSTGRES_PORT altera a porta externa sem alterar as demais configurações',()=>comAmbiente({POSTGRES_PORT:'5433'},()=>{
 assert.equal(urlBanco(),'jdbc:postgresql://127.0.0.1:5433/banco_escola');
}));
test('DATABASE_JDBC_URL explícita tem prioridade',()=>comAmbiente({
 POSTGRES_PORT:'5433',DATABASE_JDBC_URL:'jdbc:postgresql://db.local:5544/outro'
},()=>assert.equal(urlBanco(),'jdbc:postgresql://db.local:5544/outro')));
test('rejeita portas inválidas em vez de montar JDBC incorreta',()=>{
 for(const port of ['abc','0','65536','54;rm','-2']){
   comAmbiente({POSTGRES_PORT:port},()=>assert.throws(urlBanco,/POSTGRES_PORT inválida/));
 }
});
