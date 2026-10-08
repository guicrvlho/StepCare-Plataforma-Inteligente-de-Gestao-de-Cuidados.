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
        path: 'pacientes/novo',
        loadComponent: () =>
          import('./features/pacientes/paciente-form.component').then((m) => m.PacienteFormComponent),
      },
      {
        path: 'pacientes/:id/editar',
        loadComponent: () =>
          import('./features/pacientes/paciente-form.component').then((m) => m.PacienteFormComponent),
      },
      {
        path: 'pacientes/:id',
        loadComponent: () =>
          import('./features/pacientes/paciente-detalhe.component').then((m) => m.PacienteDetalheComponent),
      },
      {
        path: 'pacientes/:id/relatorio',
        loadComponent: () => import('./features/relatorio/relatorio.component').then((m) => m.RelatorioComponent),
      },
      {
        path: 'cuidadores',
        loadComponent: () => import('./features/cuidadores/cuidadores.component').then((m) => m.CuidadoresComponent),
      },
      {
        path: 'escalas',
        loadComponent: () => import('./features/escalas/escalas.component').then((m) => m.EscalasComponent),
      },
      {
        // modo simples para quem está em autocuidado (mesma tela do App do Paciente)
        path: 'meu-dia',
        loadComponent: () => import('./features/meu-dia/meu-dia.component').then((m) => m.MeuDiaComponent),
      },
      {
        path: 'medicamentos',
        loadComponent: () =>
          import('./features/medicamentos/medicamentos.component').then((m) => m.MedicamentosComponent),
      },
      {
        path: 'medicamentos/novo',
        loadComponent: () =>
          import('./features/medicamentos/medicamento-form.component').then((m) => m.MedicamentoFormComponent),
      },
      {
        path: 'medicamentos/:id/editar',
        loadComponent: () =>
          import('./features/medicamentos/medicamento-form.component').then((m) => m.MedicamentoFormComponent),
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
