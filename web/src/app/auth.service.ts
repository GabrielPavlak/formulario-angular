import {Injectable,inject,signal} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {firstValueFrom} from 'rxjs';
export interface Usuario {id:number;nome:string;email:string}
@Injectable({providedIn:'root'})
export class AuthService {
 private http=inject(HttpClient);
 readonly usuario=signal<Usuario|null>(null);
 async verificar():Promise<boolean>{
   try{this.usuario.set(await firstValueFrom(this.http.get<Usuario>('/api/auth/me')));return true;}
   catch{this.usuario.set(null);return false;}
 }
 esquecer():void{this.usuario.set(null);}
 async entrar(email:string,senha:string):Promise<void>{
   this.esquecer();
   const usuario=await firstValueFrom(this.http.post<Usuario>('/api/auth/login',{email,senha}));
   this.usuario.set(usuario);
 }
 async registrar(nome:string,email:string,senha:string):Promise<void>{
   await firstValueFrom(this.http.post('/api/auth/registrar',{nome,email,senha}));
   await this.entrar(email,senha);
 }
 async sair():Promise<void>{
   try{await firstValueFrom(this.http.post('/api/auth/sair',{}));}
   finally{this.esquecer();}
 }
}