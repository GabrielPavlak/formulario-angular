import {describe,it,expect,vi} from 'vitest';
import {TestBed} from '@angular/core/testing';
import {Router} from '@angular/router';
import {AuthService} from './auth.service';
import {EntrarComponent} from './entrar.component';

describe('Banco Escola - regressão de login e cadastro',()=>{
  async function criar(){
    const entrar=vi.fn().mockResolvedValue(undefined);
    const registrar=vi.fn().mockResolvedValue(undefined);
    const navegar=vi.fn().mockResolvedValue(true);
    await TestBed.configureTestingModule({
      imports:[EntrarComponent],
      providers:[
        {provide:AuthService,useValue:{entrar,registrar}},
        {provide:Router,useValue:{navigateByUrl:navegar}}
      ]
    }).compileComponents();
    const fixture=TestBed.createComponent(EntrarComponent);
    fixture.detectChanges();
    return {c:fixture.componentInstance,fixture,entrar,registrar,navegar};
  }

  it('permite login com e-mail e senha sem exigir nome oculto',async()=>{
    const {c,entrar,registrar,navegar}=await criar();
    expect(c.cadastro()).toBe(false);
    expect(c.form.controls.nome.value).toBe('');
    c.form.patchValue({email:'gabriel.demo@bancoescola.local',senha:'SenhaTeste2026'});
    expect(c.form.valid).toBe(true);
    await c.enviar();
    expect(entrar).toHaveBeenCalledTimes(1);
    expect(entrar).toHaveBeenCalledWith('gabriel.demo@bancoescola.local','SenhaTeste2026');
    expect(registrar).not.toHaveBeenCalled();
    expect(navegar).toHaveBeenCalledWith('/sistema');
  });

  it('exige nome completo quando muda para cadastro',async()=>{
    const {c,registrar,navegar}=await criar();
    c.alternar();
    c.form.patchValue({email:'gabriel@teste.local',senha:'SenhaTeste2026'});
    expect(c.cadastro()).toBe(true);
    expect(c.form.controls.nome.hasError('required')).toBe(true);
    await c.enviar();
    expect(registrar).not.toHaveBeenCalled();
    expect(c.erro()).toContain('nome');
    c.form.controls.nome.setValue('Gabriel Pavlak');
    expect(c.form.valid).toBe(true);
    await c.enviar();
    expect(registrar).toHaveBeenCalledTimes(1);
    expect(registrar).toHaveBeenCalledWith('Gabriel Pavlak','gabriel@teste.local','SenhaTeste2026');
    expect(navegar).toHaveBeenCalledWith('/sistema');
  });

  it('não mantém validação de nome ao voltar para login',async()=>{
    const {c}=await criar();
    c.alternar();
    expect(c.form.controls.nome.hasError('required')).toBe(true);
    c.alternar();
    c.form.patchValue({email:'gabriel@teste.local',senha:'SenhaTeste2026'});
    expect(c.form.valid).toBe(true);
    expect(c.form.controls.nome.errors).toBeNull();
  });

  it('informa quando backend está fora do ar e não navega',async()=>{
    const {c,entrar,navegar}=await criar();
    entrar.mockRejectedValueOnce({status:0});
    c.form.patchValue({email:'gabriel@teste.local',senha:'SenhaTeste2026'});
    await c.enviar();
    expect(c.erro()).toContain('Quarkus');
    expect(navegar).not.toHaveBeenCalled();
    expect(c.salvando()).toBe(false);
  });
});
