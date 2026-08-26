import { Routes } from '@angular/router';
import { roleGuard } from './core/auth/role.guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'entrar' },
  {
    path: 'entrar',
    loadComponent: () => import('./features/entrar/entrar.component').then((m) => m.EntrarComponent),
  },
  {
    path: 'inicio',
    canActivate: [roleGuard('RESPONSAVEL', 'ADMIN_ORG')],
    loadComponent: () => import('./features/inicio/inicio.component').then((m) => m.InicioComponent),
  },
  {
    path: 'responsavel',
    canActivate: [roleGuard('RESPONSAVEL', 'ADMIN_ORG')],
    loadComponent: () =>
      import('./layout/responsavel-shell/responsavel-shell.component').then((m) => m.ResponsavelShellComponent),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'pacientes' },
      {
        path: 'pacientes',
        loadComponent: () =>
          import('./features/pacientes/pacientes-lista.component').then((m) => m.PacientesListaComponent),
      },
      {
        path: 'pacientes/:id',
        loadComponent: () =>
          import('./features/pacientes/paciente-detalhe.component').then((m) => m.PacienteDetalheComponent),
      },
      {
        path: 'cuidadores',
        loadComponent: () => import('./features/cuidadores/cuidadores.component').then((m) => m.CuidadoresComponent),
      },
      {
        path: 'medicamentos',
        loadComponent: () =>
          import('./features/medicamentos/medicamentos.component').then((m) => m.MedicamentosComponent),
      },
      {
        path: 'feed',
        loadComponent: () => import('./features/feed/feed.component').then((m) => m.FeedComponent),
      },
    ],
  },
  {
    path: 'cuidador',
    canActivate: [roleGuard('CUIDADOR')],
    loadComponent: () => import('./layout/cuidador-shell/cuidador-shell.component').then((m) => m.CuidadorShellComponent),
  },
  {
    path: 'paciente',
    canActivate: [roleGuard('PACIENTE')],
    loadComponent: () => import('./layout/paciente-shell/paciente-shell.component').then((m) => m.PacienteShellComponent),
  },
  { path: '**', redirectTo: 'entrar' },
];
