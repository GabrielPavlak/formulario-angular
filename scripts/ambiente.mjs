// Funções compartilhadas pelos scripts da API: localizam o Maven Wrapper,
// conferem a versão do Java e montam a URL do PostgreSQL.
import { spawn, spawnSync } from 'node:child_process';
import { join } from 'node:path';

const windows = process.platform === 'win32';

/** Mesmo Java que o mvnw vai usar: JAVA_HOME, se existir; senão, o do PATH. */
export function conferirJava(minimo = 21) {
  const java = process.env.JAVA_HOME
    ? join(process.env.JAVA_HOME, 'bin', windows ? 'java.exe' : 'java')
    : 'java';
  const r = spawnSync(java, ['-version'], { encoding: 'utf8' });
  const saida = `${r.stderr ?? ''}${r.stdout ?? ''}`;
  const m = saida.match(/version "(\d+)(?:\.(\d+))?/);
  const versao = m ? (m[1] === '1' ? Number(m[2]) : Number(m[1])) : null;
  if (versao !== null && versao >= minimo) return;
  console.error('');
  console.error(versao === null
    ? `Java não encontrado (procurei em: ${java}).`
    : `Este projeto precisa de Java ${minimo} ou mais novo, mas o encontrado é o Java ${versao} (${java}).`);
  console.error(`Instale o JDK ${minimo}:  winget install --id EclipseAdoptium.Temurin.${minimo}.JDK -e`);
  console.error('Depois feche e abra o terminal. Se ainda assim aparecer a versão antiga, ajuste a variável JAVA_HOME');
  console.error(`para a pasta do JDK ${minimo} (ex.: C:\\Program Files\\Eclipse Adoptium\\jdk-${minimo}...).`);
  process.exit(1);
}

/**
 * Roda o Maven Wrapper da pasta api/: ele baixa o Maven sozinho na primeira
 * execução, então não é preciso instalar o Maven.
 */
export function rodarMaven(api, objetivos, env) {
  const comando = windows ? `.\\mvnw.cmd ${objetivos}` : `./mvnw ${objetivos}`;
  const filho = spawn(comando, { cwd: api, env, stdio: 'inherit', shell: true });
  filho.on('error', (erro) => {
    console.error('Falha ao executar o Maven Wrapper:', erro.message);
    process.exitCode = 1;
  });
  return filho;
}

/** Respeita DATABASE_JDBC_URL; senão usa POSTGRES_PORT (padrão 5432), a mesma do docker-compose. */
export function urlBanco() {
  if (process.env.DATABASE_JDBC_URL) return process.env.DATABASE_JDBC_URL;
  const porta = process.env.POSTGRES_PORT || '5432';
  return `jdbc:postgresql://127.0.0.1:${porta}/banco_escola`;
}
