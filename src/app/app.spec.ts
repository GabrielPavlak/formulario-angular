import { TestBed } from '@angular/core/testing';
import { App, converterCentavos, type Movimento } from './app';
import { gerarCsvExtrato } from './extrato-csv';

describe('Banco Escola - Angular / Quarkus',()=>{
  beforeEach(async()=>{
    await TestBed.configureTestingModule({imports:[App]}).compileComponents();
  });
  it('mostra login simples e aviso obrigatório de simulação',async()=>{
    const fixture=TestBed.createComponent(App);
    fixture.detectChanges();await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Banco Escola');
    expect(fixture.nativeElement.textContent).toContain('SEM DINHEIRO REAL');
    expect(fixture.nativeElement.textContent).toContain('Entrar na sua conta');
    expect(fixture.nativeElement.textContent).toContain('Acesso protegido');
    expect(fixture.nativeElement.textContent).not.toContain('Quarkus / Java');
  });
  it('converte reais em centavos sem ponto flutuante',()=>{
    expect(converterCentavos('125,50')).toBe(12550);
    expect(converterCentavos('0,01')).toBe(1);
    expect(converterCentavos('25.5')).toBe(2550);
    expect(converterCentavos('-10')).toBeNull();
    expect(converterCentavos('10,999')).toBeNull();
    expect(converterCentavos('0')).toBeNull();
  });
  it('mostra saldo consolidado, contas e atalhos do dashboard',async()=>{
    const fixture=TestBed.createComponent(App);
    fixture.detectChanges();await fixture.whenStable();
    const app=fixture.componentInstance;
    app.autenticado.set(true);
    app.contas.set([
      {id:1,name:'Conta Demonstração A',code:'SIM-00001',balanceCents:30000,entriesCount:1},
      {id:2,name:'Conta Demonstração B',code:'SIM-00002',balanceCents:15000,entriesCount:1}
    ]);
    app.resumo.set({accounts:app.contas(),totalBalanceCents:45000,recentTransactions:[],mode:'simulacao'});
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Olá, Gabriel!');
    expect(fixture.nativeElement.textContent).toContain('Saldo geral das contas');
    expect(fixture.nativeElement.textContent).toContain('R$ 450,00');
    expect(fixture.nativeElement.textContent).toContain('Conta Demonstração A');
  });
  it('revisa transferências antes de confirmar e recusa saldo insuficiente',async()=>{
    const fixture=TestBed.createComponent(App);fixture.detectChanges();await fixture.whenStable();
    const app=fixture.componentInstance;
    app.contas.set([
      {id:1,name:'Conta A',code:'SIM-00001',balanceCents:5000,entriesCount:0},
      {id:2,name:'Conta B',code:'SIM-00002',balanceCents:0,entriesCount:0}
    ]);
    app.transferencia.fromAccountId=1;app.transferencia.toAccountId=2;
    app.transferencia.amount='100,00';app.transferencia.description='Teste de saldo';
    app.revisarTransferencia();
    expect(app.revisao()).toBeNull();
    expect(app.erro()).toContain('Saldo insuficiente');
    app.transferencia.amount='25,00';
    app.revisarTransferencia();
    expect(app.revisao()?.valorCentavos).toBe(2500);
    expect(app.revisao()?.destino.id).toBe(2);
  });

  it('permite alternar exibição da senha por controle acessível',async()=>{
    const fixture=TestBed.createComponent(App);
    fixture.detectChanges();await fixture.whenStable();
    const input:HTMLInputElement=fixture.nativeElement.querySelector('#demo-password');
    const toggle:HTMLButtonElement=fixture.nativeElement.querySelector('.password-toggle');
    expect(input.type).toBe('password');
    expect(toggle.getAttribute('aria-label')).toBe('Mostrar senha');
    toggle.click();fixture.detectChanges();
    expect(input.type).toBe('text');
    expect(toggle.getAttribute('aria-label')).toBe('Ocultar senha');
  });

  it('gera CSV filtrável e impede fórmulas inseridas nas descrições',()=>{
    const row:Movimento={
      id:1,accountId:1,accountName:'Conta Demonstração',accountCode:'SIM-00001',
      categoryId:1,categoryName:'Alimentação',type:'SAIDA',amountCents:12345,
      occurredOn:'2026-12-07',description:'=2+2',transferId:null
    };
    const csv=gerarCsvExtrato([row]);
    expect(csv.startsWith('\uFEFF')).toBe(true);
    expect(csv).toContain('Alimentação');
    expect(csv).toContain('"\'=2+2"');
    expect(csv).toContain('"-123,45"');
    expect(csv.split('\r\n').filter(Boolean).length).toBe(2);
  });

  it('mantém gráfico do painel independente dos filtros do extrato',async()=>{
    const fixture=TestBed.createComponent(App);
    fixture.detectChanges();await fixture.whenStable();
    const app=fixture.componentInstance;
    app.movimentosPainel.set([{
      id:1,accountId:1,accountName:'Conta A',accountCode:'SIM-00001',
      categoryId:1,categoryName:'Educação',type:'SAIDA',amountCents:7600,
      occurredOn:'2026-12-07',description:'Material fictício',transferId:null
    }]);
    app.movimentos.set([]);
    expect(app.chart()[0].name).toBe('Educação');
    expect(app.chart()[0].value).toBe(7600);
    expect(app.movimentos()).toEqual([]);
  });
});
