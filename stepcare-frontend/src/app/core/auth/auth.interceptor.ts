import { HttpInterceptorFn } from '@angular/common/http';
import { DEBUG_USUARIO_ID_KEY } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const usuarioId = localStorage.getItem(DEBUG_USUARIO_ID_KEY);
  if (!usuarioId) {
    return next(req);
  }
  return next(req.clone({ setHeaders: { 'X-Debug-Usuario-Id': usuarioId } }));
};
