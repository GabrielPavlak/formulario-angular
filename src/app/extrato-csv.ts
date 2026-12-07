import type { Movimento } from './app';

function celulaCsv(value:string,numerico=false):string{
  const cleaned=value.replace(/\r\n|\r|\n/g,' ');
  // Texto vindo de lançamentos não deve executar fórmulas ao abrir o CSV.
  const safe=!numerico && /^[\s\uFEFF]*[=+\-@]/u.test(cleaned)?"'"+cleaned:cleaned;
  return '"'+safe.replace(/"/g,'""')+'"';
}

/** Exporta apenas os registros exibidos no extrato, em formato CSV brasileiro. */
export function gerarCsvExtrato(registros:readonly Movimento[]):string{
  const header=['Data','Descrição','Conta','Categoria','Tipo','Valor (R$)'];
  const linhas=registros.map(m=>{
    const entrada=m.type==='ENTRADA'||m.type==='TRANSFERENCIA_ENTRADA';
    const type=m.type==='ENTRADA'?'Entrada':m.type==='SAIDA'?'Saída':
      m.type==='TRANSFERENCIA_ENTRADA'?'Transferência recebida':'Transferência enviada';
    const valor=(entrada?'':'-')+(m.amountCents/100).toFixed(2).replace('.',',');
    return [
      celulaCsv(m.occurredOn),celulaCsv(m.description),
      celulaCsv(m.accountName+' ('+m.accountCode+')'),
      celulaCsv(m.categoryName??'Transferência interna'),celulaCsv(type),
      celulaCsv(valor,true)
    ].join(';');
  });
  return '\uFEFF'+[header.map(c=>celulaCsv(c)).join(';'),...linhas].join('\r\n')+'\r\n';
}
