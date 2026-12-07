import { Component, computed, HostListener, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { gerarCsvExtrato } from './extrato-csv';

/** Contratos JSON do backend Java Quarkus. Nunca guardar JWT no JavaScript. */
export interface Conta { id:number;name:string;code:string;balanceCents:number;entriesCount:number }
export interface Categoria { id:number;name:string;type:'ENTRADA'|'SAIDA' }
export type Tipo='ENTRADA'|'SAIDA'|'TRANSFERENCIA_ENTRADA'|'TRANSFERENCIA_SAIDA';
export interface Movimento {
  id:number;accountId:number;accountName:string;accountCode:string;
  categoryId:number|null;categoryName:string|null;type:Tipo;
  amountCents:number;occurredOn:string;description:string;transferId:string|null
}
interface Resumo { accounts:Conta[];totalBalanceCents:number;recentTransactions:Movimento[];mode:string }
type Pagina='inicio'|'contas'|'categorias'|'lancamentos'|'transferir'|'extrato'|'sobre';
interface Filtro {accountId:number;categoryId:number;type:string;from:string;to:string;q:string}
interface FormMovimento {accountId:number;categoryId:number;type:'ENTRADA'|'SAIDA';amount:string;occurredOn:string;description:string}
interface FormTransferencia {fromAccountId:number;toAccountId:number;amount:string;occurredOn:string;description:string}
interface Revisao {origem:Conta;destino:Conta;valorCentavos:number;descricao:string;data:string}

const localHoje=()=>{
  const d=new Date();
  return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-');
};
export function converterCentavos(raw:string):number|null{
  const text=(raw??'').trim();
  if(!/^\d{1,7}(?:[,.]\d{1,2})?$/.test(text))return null;
  const [reais,centavos='']=text.split(/[,.]/);
  const value=Number(reais)*100+Number(centavos.padEnd(2,'0'));
  return Number.isSafeInteger(value)&&value>0&&value<=999999999?value:null;
}

@Component({
  selector:'app-root',
  standalone:true,
  imports:[FormsModule],
  templateUrl:'./app.html',
  styleUrl:'./app.css'
})
export class App implements OnInit {
  readonly pagina=signal<Pagina>('inicio');
  readonly autenticado=signal(false);
  readonly carregando=signal(false);
  readonly salvando=signal(false);
  readonly senha=signal('');
  readonly mensagem=signal('');
  readonly erro=signal('');
  readonly contas=signal<Conta[]>([]);
  readonly categorias=signal<Categoria[]>([]);
  readonly movimentos=signal<Movimento[]>([]);
  readonly movimentosPainel=signal<Movimento[]>([]);
  readonly resumo=signal<Resumo|null>(null);
  readonly contaSelecionada=signal<number>(0);
  readonly saldoOculto=signal(false);
  readonly senhaVisivel=signal(false);
  readonly atualizadoEm=signal<Date|null>(null);
  readonly revisao=signal<Revisao|null>(null);
  readonly comprovante=signal<string|null>(null);
  private csrfToken='';
  private idempotencia:{assinatura:string;chave:string}|null=null;
  readonly secoes: {id:Pagina;nome:string;icone:string}[]=[
    {id:'inicio',nome:'Início',icone:'⌂'},
    {id:'contas',nome:'Contas',icone:'▣'},
    {id:'categorias',nome:'Categorias',icone:'▦'},
    {id:'lancamentos',nome:'Lançamentos',icone:'＋'},
    {id:'transferir',nome:'Transferências',icone:'⇄'},
    {id:'extrato',nome:'Extrato e filtros',icone:'≡'},
    {id:'sobre',nome:'Sobre o projeto',icone:'ⓘ'}
  ];
  readonly hoje=localHoje();
  readonly nomePagina=computed(()=>this.secoes.find(item=>item.id===this.pagina())?.nome??'Início');
  readonly contaAtual=computed(()=>this.contas().find(c=>c.id===this.contaSelecionada())??null);
  readonly categoriasLancamento=computed(()=>this.categorias().filter(c=>c.type===this.lancamento.type));
  readonly entradasPeriodo=computed(()=>this.movimentos().filter(m=>m.type==='ENTRADA').reduce((a,m)=>a+m.amountCents,0));
  readonly saidasPeriodo=computed(()=>this.movimentos().filter(m=>m.type==='SAIDA').reduce((a,m)=>a+m.amountCents,0));
  readonly chart=computed(()=>{
    const category=new Map<string,number>();
    for(const mov of this.movimentosPainel()){
      if(mov.type!=='SAIDA')continue;
      const name=mov.categoryName??'Outros';
      category.set(name,(category.get(name)??0)+mov.amountCents);
    }
    const rows=[...category.entries()].sort((a,b)=>b[1]-a[1]).slice(0,6);
    const max=Math.max(1,...rows.map(x=>x[1]));
    return rows.map(([name,value])=>({name,value,width:Math.max(3,Math.round(value/max*100))}));
  });
  readonly filtros:Filtro={accountId:0,categoryId:0,type:'',from:'',to:'',q:''};
  readonly lancamento:FormMovimento={
    accountId:0,categoryId:0,type:'ENTRADA',amount:'',occurredOn:localHoje(),description:''
  };
  readonly transferencia:FormTransferencia={
    fromAccountId:0,toAccountId:0,amount:'',occurredOn:localHoje(),description:''
  };
  contaNome='';
  categoriaNome='';
  categoriaTipo:'ENTRADA'|'SAIDA'='SAIDA';

  async ngOnInit():Promise<void>{
    try{
      const session=await this.api<{user:string;csrfToken:string}>('/api/auth/me');
      this.csrfToken=session.csrfToken;
      this.autenticado.set(true);
      await this.carregar();
    }catch{this.autenticado.set(false);}
  }
  async entrar():Promise<void>{
    this.erro.set('');this.salvando.set(true);
    try{
      const data=await this.api<{user:string;csrfToken:string}>('/api/auth/login',{
        method:'POST',body:JSON.stringify({usuario:'demo',senha:this.senha()})
      });
      this.csrfToken=data.csrfToken;
      this.senha.set('');
      this.autenticado.set(true);
      await this.carregar();
    }catch(e){this.erro.set(this.erroDaApi(e));}
    finally{this.salvando.set(false);}
  }
  async sair():Promise<void>{
    try{await this.api('/api/auth/logout',{method:'POST'});}catch{}
    this.csrfToken='';this.autenticado.set(false);this.senha.set('');this.contas.set([]);
    this.categorias.set([]);this.movimentos.set([]);this.movimentosPainel.set([]);this.resumo.set(null);
    this.atualizadoEm.set(null);this.senhaVisivel.set(false);
    this.mensagem.set('');this.erro.set('');this.revisao.set(null);
  }
  private async api<T=unknown>(url:string,options:RequestInit={}):Promise<T>{
    const method=options.method??'GET';
    const headers:Record<string,string>={};
    if(options.body)headers['Content-Type']='application/json';
    if(!['GET','HEAD'].includes(method.toUpperCase())&&this.csrfToken&&url!=='/api/auth/login')
      headers['X-CSRF-Token']=this.csrfToken;
    const response=await fetch(url,{...options,credentials:'same-origin',
      headers:{...headers,...(options.headers??{})}});
    if(!response.ok){
      const body=await response.json().catch(()=>null);
      if(response.status===401&&url!=='/api/auth/login'){this.autenticado.set(false);}
      throw new Error(body?.error??'Falha ao consultar a API Quarkus ('+response.status+').');
    }
    return response.json() as Promise<T>;
  }
  private erroDaApi(e:unknown):string{
    return e instanceof Error?e.message:'Não foi possível realizar a operação.';
  }
  async carregar():Promise<void>{
    this.carregando.set(true);this.erro.set('');
    try{
      const [overview,categories,dashboard]=await Promise.all([
        this.api<Resumo>('/api/overview'),this.api<Categoria[]>('/api/categories'),
        this.api<Movimento[]>('/api/transactions')
      ]);
      this.resumo.set(overview);this.contas.set(overview.accounts);
      this.categorias.set(categories);this.movimentosPainel.set(dashboard);
      this.atualizadoEm.set(new Date());
      if(!overview.accounts.some(c=>c.id===this.contaSelecionada())){
        this.contaSelecionada.set(overview.accounts[0]?.id??0);
      }
      if(!overview.accounts.some(c=>c.id===this.lancamento.accountId))
        this.lancamento.accountId=overview.accounts[0]?.id??0;
      if(!overview.accounts.some(c=>c.id===this.transferencia.fromAccountId))
        this.transferencia.fromAccountId=overview.accounts[0]?.id??0;
      if(!overview.accounts.some(c=>c.id===this.transferencia.toAccountId)
          ||this.transferencia.fromAccountId===this.transferencia.toAccountId)
        this.transferencia.toAccountId=overview.accounts.find(c=>c.id!==this.transferencia.fromAccountId)?.id??0;
      await this.buscarTransacoes();
    }catch(e){this.erro.set(this.erroDaApi(e));}
    finally{this.carregando.set(false);}
  }
  async buscarTransacoes():Promise<void>{
    const qs=new URLSearchParams();
    if(this.filtros.accountId)qs.set('accountId',String(this.filtros.accountId));
    if(this.filtros.categoryId)qs.set('categoryId',String(this.filtros.categoryId));
    if(this.filtros.type)qs.set('type',this.filtros.type);
    if(this.filtros.from)qs.set('from',this.filtros.from);
    if(this.filtros.to)qs.set('to',this.filtros.to);
    if(this.filtros.q.trim())qs.set('q',this.filtros.q.trim());
    try{this.movimentos.set(await this.api<Movimento[]>('/api/transactions?'+qs.toString()));}
    catch(e){this.erro.set(this.erroDaApi(e));}
  }
  limparFiltros():void{
    Object.assign(this.filtros,{accountId:0,categoryId:0,type:'',from:'',to:'',q:''});
    void this.buscarTransacoes();
  }
  ir(page:Pagina):void{
    this.pagina.set(page);this.erro.set('');this.mensagem.set('');this.revisao.set(null);
  }
  selecionarConta(value:number|string):void{this.contaSelecionada.set(Number(value));}
  extratoDaConta(id:number):void{
    this.filtros.accountId=id;
    this.ir('extrato');
    void this.buscarTransacoes();
  }
  horarioAtualizacao():string{
    const value=this.atualizadoEm();
    return value?new Intl.DateTimeFormat('pt-BR',{hour:'2-digit',minute:'2-digit'}).format(value):'--:--';
  }
  exportarCsv():void{
    if(!this.movimentos().length){
      this.erro.set('Não há transações nos filtros selecionados para exportar.');
      return;
    }
    const conteudo=gerarCsvExtrato(this.movimentos());
    const blob=new Blob([conteudo],{type:'text/csv;charset=utf-8;'});
    const url=URL.createObjectURL(blob);
    const link=document.createElement('a');
    link.href=url;
    link.download='banco-escola-extrato-'+this.hoje+'.csv';
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(()=>URL.revokeObjectURL(url),0);
    this.erro.set('');
    this.mensagem.set('Extrato exportado em CSV.');
  }
  dinheiro(cents:number):string{
    return new Intl.NumberFormat('pt-BR',{style:'currency',currency:'BRL'}).format(cents/100);
  }
  saldoVisual(cents:number):string{return this.saldoOculto()?'R$ ••••••':this.dinheiro(cents);}
  dataBR(iso:string):string{
    const [ano,mes,dia]=iso.split('-');
    return ano&&mes&&dia?dia+'/'+mes+'/'+ano:iso;
  }
  entrada(type:Tipo):boolean{return type==='ENTRADA'||type==='TRANSFERENCIA_ENTRADA';}
  descricaoTipo(type:Tipo):string{
    return ({ENTRADA:'Entrada',SAIDA:'Saída',TRANSFERENCIA_ENTRADA:'Transferência recebida',
      TRANSFERENCIA_SAIDA:'Transferência enviada'} as Record<Tipo,string>)[type];
  }
  alternarTipo():void{
    this.lancamento.categoryId=0;
    const first=this.categoriasLancamento()[0];
    this.lancamento.categoryId=first?.id??0;
  }
  private async gravar(action:()=>Promise<unknown>,success:string):Promise<boolean>{
    this.salvando.set(true);this.erro.set('');this.mensagem.set('');
    try{
      await action();
      await this.carregar();
      this.mensagem.set(success);return true;
    }catch(e){this.erro.set(this.erroDaApi(e));return false;}
    finally{this.salvando.set(false);}
  }
  async criarConta():Promise<void>{
    const name=this.contaNome.trim();
    if(name.length<3){this.erro.set('Informe um nome de conta com pelo menos 3 caracteres.');return;}
    const ok=await this.gravar(()=>this.api('/api/accounts',{method:'POST',
      body:JSON.stringify({name})}),'Conta fictícia cadastrada.');
    if(ok){this.contaNome='';this.ir('contas');this.mensagem.set('Conta fictícia cadastrada.');}
  }
  async criarCategoria():Promise<void>{
    const name=this.categoriaNome.trim();
    if(name.length<3){this.erro.set('Informe um nome válido para a categoria.');return;}
    const ok=await this.gravar(()=>this.api('/api/categories',{method:'POST',
      body:JSON.stringify({name,type:this.categoriaTipo})}),'Categoria cadastrada.');
    if(ok){this.categoriaNome='';this.ir('categorias');this.mensagem.set('Categoria cadastrada.');}
  }
  async criarLancamento():Promise<void>{
    const cents=converterCentavos(this.lancamento.amount);
    if(cents===null){this.erro.set('Informe um valor positivo; exemplo: 150,75.');return;}
    if(!this.lancamento.accountId||!this.lancamento.categoryId){
      this.erro.set('Selecione conta e categoria.');return;
    }
    const ok=await this.gravar(()=>this.api('/api/transactions',{method:'POST',
      body:JSON.stringify({...this.lancamento,amountCents:cents})}),
      'Lançamento de demonstração registrado com sucesso.');
    if(ok){
      this.lancamento.amount='';this.lancamento.description='';
      this.ir('extrato');this.mensagem.set('Lançamento registrado. Consulte o extrato.');
    }
  }
  revisarTransferencia():void{
    this.erro.set('');
    const cents=converterCentavos(this.transferencia.amount);
    if(cents===null){this.erro.set('Informe um valor positivo válido.');return;}
    const origem=this.contas().find(c=>c.id===this.transferencia.fromAccountId);
    const destino=this.contas().find(c=>c.id===this.transferencia.toAccountId);
    if(!origem||!destino||origem.id===destino.id){
      this.erro.set('Selecione duas contas fictícias diferentes.');return;
    }
    if(cents>origem.balanceCents){this.erro.set('Saldo insuficiente na conta de origem.');return;}
    if(this.transferencia.description.trim().length<3){
      this.erro.set('Informe uma descrição com pelo menos 3 caracteres.');return;
    }
    this.revisao.set({origem,destino,valorCentavos:cents,descricao:this.transferencia.description,
      data:this.transferencia.occurredOn});
  }
  async confirmarTransferencia():Promise<void>{
    const review=this.revisao();
    if(!review||this.salvando())return;
    this.revisao.set(null);
    const assinatura=JSON.stringify([review.origem.id,review.destino.id,review.valorCentavos,
      review.descricao,review.data]);
    if(this.idempotencia?.assinatura!==assinatura){
      this.idempotencia={assinatura,chave:globalThis.crypto?.randomUUID?.()??('demo-'+Date.now()+'-'+Math.random())};
    }
    const chave=this.idempotencia.chave;
    const ok=await this.gravar(async()=>{
      const response=await this.api<{id:string;duplicate:boolean}>('/api/transfers',{method:'POST',
        body:JSON.stringify({fromAccountId:review.origem.id,toAccountId:review.destino.id,
          amountCents:review.valorCentavos,occurredOn:review.data,
          description:review.descricao,requestKey:chave})});
      this.comprovante.set('BANCO ESCOLA — COMPROVANTE DE SIMULAÇÃO\n'+
        'Operação: '+response.id+'\nData: '+this.dataBR(review.data)+
        '\nOrigem: '+review.origem.code+'\nDestino: '+review.destino.code+
        '\nValor: '+this.dinheiro(review.valorCentavos)+
        '\nDescrição: '+review.descricao+'\nSEM VALIDADE BANCÁRIA');
    },'Transferência fictícia concluída. Duas contas foram atualizadas.');
    if(ok){
      this.idempotencia=null;this.transferencia.amount='';this.transferencia.description='';
      this.pagina.set('extrato');
    }
  }
  @HostListener('document:keydown.escape')
  fecharDialogo():void{
    if(this.revisao())this.revisao.set(null);
    else if(this.comprovante())this.comprovante.set(null);
  }
}
