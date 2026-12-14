import {CanActivateFn,Router} from '@angular/router';
import {inject} from '@angular/core';
import {AuthService} from './auth.service';
export const authGuard:CanActivateFn=async()=>{
 const auth=inject(AuthService),router=inject(Router);
 return (auth.usuario()||await auth.verificar())?true:router.parseUrl('/entrar');
};