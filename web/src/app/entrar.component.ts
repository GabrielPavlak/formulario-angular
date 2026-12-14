import {Component,inject,signal} from '@angular/core';
import {FormBuilder,ReactiveFormsModule,Validators} from '@angular/forms';
import {Router} from '@angular/router';
import {MatCardModule} from '@angular/material/card';
import {MatButtonModule} from '@angular/material/button';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {AuthService} from './auth.service';
@Component({standalone:true,selector:'app-entrar',
 imports:[ReactiveFormsModule,MatCardModule,MatButtonModule,MatFormFieldModule,MatInputModule],
 templateUrl:'./entrar.component.html',styleUrl:'./entrar.component.css'})
export class EntrarComponent {
 private fb=inject(FormBuilder).nonNullable;
 private auth=inject(AuthService);
 private router=inject(Router);
 readonly cadastro=signal(false);
 readonly mostrarSenha=signal(false);
 readonly salvando=signal(false);
 readonly erro=signal('');
 readonly form=this.fb.group({
   nome:['',[Validators.required,Validators.minLength(2)]],
   email:['',[Validators.required,Validators.email]],
   senha:['',[Validators.required,Validators.minLength(8)]]
 });
 alternar():void{this.cadastro.set(!this.cadastro());this.erro.set('');}
 async enviar():Promise<void>{
   this.erro.set('');
   if(this.form.invalid){this.form.markAllAsTouched();return;}
   this.salvando.set(true);
   const {nome,email,senha}=this.form.getRawValue();
   try{
     if(this.cadastro())await this.auth.registrar(nome,email,senha);
     else await this.auth.entrar(email,senha);
     await this.router.navigateByUrl('/sistema');
   }catch(e:any){
     if(e?.status===0){
       this.erro.set('Não foi possível conectar ao servidor. Verifique se o Quarkus e o PostgreSQL estão iniciados.');
     }else{
       this.erro.set(e?.error?.erro??'Não foi possível entrar. Confira seus dados.');
     }
   }
   finally{this.salvando.set(false);}
 }
}