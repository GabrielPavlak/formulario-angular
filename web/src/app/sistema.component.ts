import {Component,OnInit,inject,signal,computed} from '@angular/core';
import {CommonModule} from '@angular/common';
import {HttpClient,HttpParams} from '@angular/common/http';
import {Router} from '@angular/router';
import {ReactiveFormsModule,FormBuilder,Validators} from '@angular/forms';
import {firstValueFrom} from 'rxjs';
import {toSignal} from '@angular/core/rxjs-interop';
import {MatButtonModule} from '@angular/material/button';
import {MatCardModule} from '@angular/material/card';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatSelectModule} from '@angular/material/select';
import {AuthService} from './auth.service';
import {reais,dataBR,extratoCsv} from './format';

interface Conta {id:number;nome:string;saldoInicial:number;saldo:number}
interface Categoria {id:number;nome:string;tipo:'E'|'S'}
interface Transacao {id:number;descricao:string;valor:number;tipo:'E'|'S';
 datatransacao:string;contaId:number;contaNome:string;categoriaId:number|null;
 categoriaNome:string|null;transferenciaId:string|null}
interface Painel {saldoGeral:number;contas:Conta[];ultimas:Transacao[];
 entradasMes:number;saidasMes:number;resultadoMes:number;
 porCategoria:Record<string,number>;mes:string}
type Pagina='inicio'|'contas'|'categorias'|'transacoes'|'lancar'|'transferir';

@Component({standalone:true,selector:'app-sistema',
 imports:[CommonModule,ReactiveFormsModule,MatButtonModule,MatCardModule,
  MatFormFieldModule,MatInputModule,MatSelectModule],
 templateUrl:'./sistema.component.html',styleUrl:'./sistema.component.css'})
export class SistemaComponent implements OnInit {
 readonly auth=inject(AuthService);
 private fb=inject(FormBuilder).nonNullable;
 private http=inject(HttpClient);
 private router=inject(Router);
 readonly pagina=signal<Pagina>('inicio');
 readonly carregando=signal(false);
 readonly salvando=signal(false);
 readonly erro=signal('');
 readonly aviso=signal('');
 readonly ocultarSaldo=signal(false);
 readonly contas=signal<Conta[]>([]);
 readonly categorias=signal<Categoria[]>([]);
 readonly transacoes=signal<Transacao[]>([]);
 readonly painel=signal<Painel|null>(null);
 readonly editandoConta=signal<number|null>(null);
 readonly editandoCategoria=signal<number|null>(null);
 readonly editandoTransacao=signal<number|null>(null);
 readonly revisao=signal<{origem:Conta;destino:Conta;valor:number;descricao:string;data:string}|null>(null);
 private chaveTransferencia:{assinatura:string;id:string}|null=null;
 readonly mes=signal(new Date().toISOString().slice(0,7));
 readonly menu:{id:Pagina;nome:string;icone:string}[]=[
  {id:'inicio',nome:'Início',icone:'⌂'}, {id:'contas',nome:'Contas',icone:'▣'},
  {id:'categorias',nome:'Categorias',icone:'▥'}, {id:'transacoes',nome:'Transações',icone:'≡'},
  {id:'lancar',nome:'Novo lançamento',icone:'＋'}, {id:'transferir',nome:'Transferir',icone:'⇄'}
 ];
 readonly contaForm=this.fb.group({
  nome:['',[Validators.required,Validators.minLength(2),Validators.maxLength(100)]],
  saldoInicial:[0,[Validators.required,Validators.min(0)]]
 });
 readonly categoriaForm=this.fb.group({
  nome:['',[Validators.required,Validators.minLength(2)]],
  tipo:['S',[Validators.required]]
 });
 readonly transacaoForm=this.fb.group({
  descricao:['',[Validators.required,Validators.minLength(3),Validators.maxLength(500)]],
  valor:[0,[Validators.required,Validators.min(.01)]],
  tipo:['S',[Validators.required]],
  datatransacao:[this.hoje(),[Validators.required]],
  contaId:[0,[Validators.min(1)]],categoriaId:[0,[Validators.min(1)]]
 });
 readonly transferForm=this.fb.group({
  origemId:[0,[Validators.min(1)]],destinoId:[0,[Validators.min(1)]],
  valor:[0,[Validators.min(.01)]],
  data:[this.hoje(),[Validators.required]],
  descricao:['Transferência entre minhas contas',[Validators.required,Validators.minLength(3)]]
 });
 readonly filtroForm=this.fb.group({
  contaId:[''],categoriaId:[''],tipo:[''],mes:[''],busca:['']
 });
 readonly tipoAtual=toSignal(this.transacaoForm.controls.tipo.valueChanges,{
  initialValue:this.transacaoForm.controls.tipo.value
 });
 readonly categoriasDisponiveis=computed(()=>
  this.categorias().filter(c=>c.tipo===this.tipoAtual())
 );
 readonly porCategoria=computed(()=>{
  const mapa=this.painel()?.porCategoria??{};
  const total=Object.values(mapa).reduce((a,b)=>a+Number(b),0)||1;
  return Object.entries(mapa).sort((a,b)=>b[1]-a[1]).slice(0,6)
   .map(([nome,valor])=>({nome,valor,percent:Math.round(Number(valor)/total*100)}));
 });
 readonly mesTexto=computed(()=>new Intl.DateTimeFormat('pt-BR',{month:'long',year:'numeric'})
   .format(new Date(this.mes()+'-01T12:00:00')));
 readonly reais=reais;
 readonly dataBR=dataBR;
 hoje():string{const d=new Date();return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-');}
 readonly titulo=computed(()=>this.menu.find(p=>p.id===this.pagina())?.nome??'Início');
 ngOnInit():void{void this.carregar();}
 private async get<T>(url:string,params?:HttpParams):Promise<T>{
  return firstValueFrom(this.http.get<T>(url,{params}));
 }
 private async escrever<T>(url:string,method:'POST'|'PUT'|'DELETE',body?:unknown):Promise<T>{
  if(method==='POST')return firstValueFrom(this.http.post<T>(url,body??{}));
  if(method==='PUT')return firstValueFrom(this.http.put<T>(url,body??{}));
  return firstValueFrom(this.http.delete<T>(url));
 }
 private falha(e:any):void{
  this.erro.set(e?.error?.erro??'Não foi possível concluir a operação.');
  if(e?.status===401){
   this.auth.esquecer();
   void this.router.navigateByUrl('/entrar');
  }
 }
 async carregar():Promise<void>{
  this.carregando.set(true);
  try{
   const [painel,contas,categorias]=await Promise.all([
    this.get<Painel>('/api/painel',new HttpParams().set('mes',this.mes())),
    this.get<Conta[]>('/api/contas'),
    this.get<Categoria[]>('/api/categorias')
   ]);
   this.painel.set(painel);this.contas.set(contas);this.categorias.set(categorias);
   if(contas.length){
     if(!this.transacaoForm.controls.contaId.value)this.transacaoForm.controls.contaId.setValue(contas[0].id);
     if(!this.transferForm.controls.origemId.value)this.transferForm.controls.origemId.setValue(contas[0].id);
     if(!this.transferForm.controls.destinoId.value)this.transferForm.controls.destinoId.setValue(contas[1]?.id??0);
   }
   await this.filtrar();
  }catch(e){this.falha(e);}
  finally{this.carregando.set(false);}
 }
 async filtrar():Promise<void>{
  let params=new HttpParams();
  const f=this.filtroForm.getRawValue();
  for(const [key,value] of Object.entries(f))if(value)params=params.set(key,value);
  try{this.transacoes.set(await this.get<Transacao[]>('/api/transacoes',params));}
  catch(e){this.falha(e);}
 }
 limparFiltros():void{this.filtroForm.reset();void this.filtrar();}
 abrir(p:Pagina):void{this.pagina.set(p);this.erro.set('');this.aviso.set('');}
 async sair():Promise<void>{
  try{await this.auth.sair();}catch{}
  await this.router.navigateByUrl('/entrar');
 }
 mesAnterior():void{this.mudarMes(-1);}
 mesProximo():void{this.mudarMes(1);}
 private mudarMes(delta:number):void{
  const [year,month]=this.mes().split('-').map(Number);
  const date=new Date(year,month-1+delta,1);
  this.mes.set([date.getFullYear(),String(date.getMonth()+1).padStart(2,'0')].join('-'));
  void this.carregar();
 }
 formatarTipo(t:Transacao):string{
  if(t.transferenciaId)return t.tipo==='E'?'Transferência recebida':'Transferência enviada';
  return t.tipo==='E'?'Entrada':'Saída';
 }
 async executar<T>(call:()=>Promise<T>,message:string,after?:()=>void):Promise<boolean>{
  this.erro.set('');this.aviso.set('');this.salvando.set(true);
  try{await call();after?.();await this.carregar();this.aviso.set(message);return true;}
  catch(e){this.falha(e);return false;}
  finally{this.salvando.set(false);}
 }
 editarConta(c:Conta):void{
  this.editandoConta.set(c.id);this.contaForm.setValue({nome:c.nome,saldoInicial:c.saldoInicial});
  this.abrir('contas');
 }
 novaConta():void{this.editandoConta.set(null);this.contaForm.reset({nome:'',saldoInicial:0});this.abrir('contas');}
 async salvarConta():Promise<void>{
  if(this.contaForm.invalid){this.contaForm.markAllAsTouched();return;}
  const id=this.editandoConta();const body=this.contaForm.getRawValue();
  await this.executar(()=>this.escrever('/api/contas'+(id?'/'+id:''),id?'PUT':'POST',body),
   id?'Conta atualizada.':'Conta criada.',()=>this.novaConta());
 }
 async excluirConta(c:Conta):Promise<void>{
  if(!confirm('Excluir a conta "'+c.nome+'"?'))return;
  await this.executar(()=>this.escrever('/api/contas/'+c.id,'DELETE'),'Conta excluída.');
 }
 editarCategoria(c:Categoria):void{
  this.editandoCategoria.set(c.id);this.categoriaForm.setValue({nome:c.nome,tipo:c.tipo});
  this.abrir('categorias');
 }
 novaCategoria():void{this.editandoCategoria.set(null);this.categoriaForm.reset({nome:'',tipo:'S'});}
 async salvarCategoria():Promise<void>{
  if(this.categoriaForm.invalid){this.categoriaForm.markAllAsTouched();return;}
  const id=this.editandoCategoria();
  await this.executar(()=>this.escrever('/api/categorias'+(id?'/'+id:''),id?'PUT':'POST',this.categoriaForm.getRawValue()),
   id?'Categoria atualizada.':'Categoria cadastrada.',()=>this.novaCategoria());
 }
 async excluirCategoria(c:Categoria):Promise<void>{
  if(!confirm('Excluir a categoria "'+c.nome+'"?'))return;
  await this.executar(()=>this.escrever('/api/categorias/'+c.id,'DELETE'),'Categoria excluída.');
 }
 novoLancamento():void{
  this.editandoTransacao.set(null);
  this.transacaoForm.reset({descricao:'',valor:0,tipo:'S',datatransacao:this.hoje(),
    contaId:this.contas()[0]?.id??0,categoriaId:0});
  this.abrir('lancar');
 }
 editarLancamento(t:Transacao):void{
  if(t.transferenciaId){this.erro.set('Transferências não podem ser editadas separadamente.');return;}
  this.editandoTransacao.set(t.id);
  this.transacaoForm.setValue({descricao:t.descricao,valor:t.valor,tipo:t.tipo,
    datatransacao:t.datatransacao,contaId:t.contaId,categoriaId:t.categoriaId??0});
  this.abrir('lancar');
 }
 tipoMudou():void{this.transacaoForm.controls.categoriaId.setValue(0);}
 async salvarTransacao():Promise<void>{
  if(this.transacaoForm.invalid){this.transacaoForm.markAllAsTouched();return;}
  const id=this.editandoTransacao();const body=this.transacaoForm.getRawValue();
  const ok=await this.executar(()=>this.escrever('/api/transacoes'+(id?'/'+id:''),id?'PUT':'POST',body),
   id?'Lançamento atualizado.':'Lançamento registrado.',()=>this.novoLancamento());
  if(ok){this.abrir('transacoes');this.aviso.set(id?'Lançamento atualizado.':'Lançamento registrado.');}
 }
 async excluirTransacao(t:Transacao):Promise<void>{
  if(!confirm('Excluir a transação selecionada?'))return;
  await this.executar(()=>this.escrever('/api/transacoes/'+t.id,'DELETE'),'Transação excluída.');
 }
 revisarTransferencia():void{
  if(this.transferForm.invalid){this.transferForm.markAllAsTouched();return;}
  const f=this.transferForm.getRawValue();
  const origem=this.contas().find(c=>c.id===f.origemId);
  const destino=this.contas().find(c=>c.id===f.destinoId);
  if(!origem||!destino||origem.id===destino.id){
    this.erro.set('Escolha duas contas diferentes.');return;
  }
  if(f.valor>origem.saldo){this.erro.set('Saldo insuficiente na origem.');return;}
  this.revisao.set({origem,destino,valor:f.valor,descricao:f.descricao,data:f.data});
 }
 async confirmarTransferencia():Promise<void>{
  const r=this.revisao();if(!r)return;
  const signature=JSON.stringify([r.origem.id,r.destino.id,r.valor,r.data,r.descricao]);
  if(this.chaveTransferencia?.assinatura!==signature)
   this.chaveTransferencia={assinatura:signature,id:crypto.randomUUID()};
  const body={origemId:r.origem.id,destinoId:r.destino.id,
    valor:r.valor,data:r.data,descricao:r.descricao,requisicaoId:this.chaveTransferencia.id};
  const ok=await this.executar(()=>this.escrever('/api/transferencias','POST',body),'Transferência concluída.');
  if(ok){this.chaveTransferencia=null;this.revisao.set(null);this.transferForm.patchValue({valor:0});this.abrir('transacoes');}
 }
 exportar():void{
  if(!this.transacoes().length){this.erro.set('Não há registros para exportar.');return;}
  const csv=extratoCsv(this.transacoes());
  const url=URL.createObjectURL(new Blob([csv],{type:'text/csv;charset=utf-8;'}));
  const a=document.createElement('a');a.href=url;a.download='extrato-banco-escola.csv';
  document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),0);
 }
}
