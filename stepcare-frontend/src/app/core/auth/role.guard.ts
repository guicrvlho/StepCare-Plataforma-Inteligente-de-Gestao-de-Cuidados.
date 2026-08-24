import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { RolePrincipal } from '../models/usuario.model';

export function roleGuard(...rolesPermitidas: RolePrincipal[]): CanActivateFn {
  return async () => {
    const authService = inject(AuthService);
    const router = inject(Router);

    const usuario = await authService.restaurarSessao();

    if (!usuario || !rolesPermitidas.includes(usuario.rolePrincipal)) {
      return router.createUrlTree(['/entrar']);
    }
    return true;
  };
}
