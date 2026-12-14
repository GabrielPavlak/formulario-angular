import {Routes} from '@angular/router';
import {authGuard} from './auth.guard';
import {EntrarComponent} from './entrar.component';
import {SistemaComponent} from './sistema.component';
export const routes:Routes=[
 {path:'entrar',component:EntrarComponent},
 {path:'sistema',component:SistemaComponent,canActivate:[authGuard]},
 {path:'',pathMatch:'full',redirectTo:'sistema'},
 {path:'**',redirectTo:'sistema'}
];