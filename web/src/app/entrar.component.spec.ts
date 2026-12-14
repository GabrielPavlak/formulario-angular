import {describe,it,expect,beforeEach} from 'vitest';
import {TestBed} from '@angular/core/testing';
import {provideRouter} from '@angular/router';
import {EntrarComponent} from './entrar.component';
import {AuthService} from './auth.service';

describe('Banco Escola - tela de entrada',()=>{
 let tela:EntrarComponent;
 beforeEach(()=>{
   TestBed.configureTestingModule({
     imports:[EntrarComponent],
     providers:[provideRouter([]),{provide:AuthService,useValue:{}}]
   });
   tela=TestBed.createComponent(EntrarComponent).componentInstance;
 });
 it('aceita login só com e-mail e senha, sem exigir o nome',()=>{
   tela.form.patchValue({email:'gabriel@teste.local',senha:'senha1234'});
   expect(tela.form.valid).toBe(true);
 });
 it('exige o nome ao criar cadastro e volta a dispensar ao retornar para o login',()=>{
   tela.form.patchValue({email:'gabriel@teste.local',senha:'senha1234'});
   tela.alternar();
   expect(tela.form.valid).toBe(false);
   tela.form.patchValue({nome:'Gabriel'});
   expect(tela.form.valid).toBe(true);
   tela.alternar();
   tela.form.patchValue({nome:''});
   expect(tela.form.valid).toBe(true);
 });
});
