import {HttpInterceptorFn} from '@angular/common/http';
export const csrfInterceptor:HttpInterceptorFn=(request,next)=>{
 const write=!['GET','HEAD','OPTIONS'].includes(request.method.toUpperCase());
 const headers=write?request.headers.set('X-Requested-With','XMLHttpRequest'):request.headers;
 return next(request.clone({withCredentials:true,headers}));
};