export function reais(v:number|string):string{
 const n=Number(v);return new Intl.NumberFormat('pt-BR',{style:'currency',currency:'BRL'}).format(Number.isFinite(n)?n:0);
}
export function dataBR(date:string):string{
 const [y,m,d]=date.split('-');return y&&m&&d?d+'/'+m+'/'+y:date;
}
export function extratoCsv(rows:readonly {datatransacao:string;descricao:string;tipo:string;valor:number;contaNome:string;categoriaNome:string|null}[]):string{
 const guard=(s:string)=>'"'+(/^[\s]*[=+@\-]/.test(s)?"'"+s:s).replace(/\r\n|\n|\r/g,' ').replace(/"/g,'""')+'"';
 const lines=rows.map(t=>{
   const valor=((t.tipo==='S'?-1:1)*Number(t.valor)).toFixed(2).replace('.',',');
   const texto=[dataBR(t.datatransacao),t.descricao,t.contaNome,
     t.categoriaNome??'Transferência',t.tipo==='E'?'Entrada':'Saída'];
   return [...texto.map(guard),'"'+valor+'"'].join(';');
 });
 return '\uFEFF'+[['Data','Descrição','Conta','Categoria','Tipo','Valor (R$)'].map(guard).join(';'),...lines].join('\r\n')+'\r\n';
}