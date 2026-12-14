import {describe,it,expect} from 'vitest';
import {reais,dataBR,extratoCsv} from './format';
describe('Banco Escola - utilidades de valores e extrato',()=>{
 it('formata dinheiro de forma brasileira',()=>expect(reais(1234.56)).toContain('1.234,56'));
 it('formata data da transação',()=>expect(dataBR('2026-12-14')).toBe('14/12/2026'));
 it('exporta apenas linhas selecionadas com BOM e separador ;',()=>{
   const csv=extratoCsv([{datatransacao:'2026-12-14',descricao:'Compra no mercado',tipo:'S',valor:54.3,
      contaNome:'Gabriel - Conta corrente',categoriaNome:'Alimentação'}]);
   expect(csv.startsWith('\uFEFF')).toBe(true);
   expect(csv).toContain('"14/12/2026"');
   expect(csv).toContain('"-54,30"');
   expect(csv.split('\r\n').filter(Boolean).length).toBe(2);
 });
 it('neutraliza fórmulas maliciosas antes de exportar',()=>{
   const csv=extratoCsv([{datatransacao:'2026-12-14',descricao:'=HYPERLINK("http://example.com")',
     tipo:'E',valor:100,contaNome:'Conta teste',categoriaNome:'Receita'}]);
   expect(csv).toContain('\'=HYPERLINK');
 });
});
