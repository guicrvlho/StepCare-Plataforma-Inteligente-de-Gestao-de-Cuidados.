import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { MeuDiaComponent } from '../../features/meu-dia/meu-dia.component';

/** App do Paciente (login próprio): só a tela "Meu dia", simples e com letras grandes. */
@Component({
  selector: 'app-paciente-shell',
  standalone: true,
  imports: [MeuDiaComponent],
  template: `
    <header class="top-bar">
      <span class="brand">StepCare</span>
      <div class="usuario">
        <span class="nome">{{ authService.usuarioAtual()?.nome }}</span>
        <button type="button" class="icon-btn" (click)="sair()" title="Sair" aria-label="Sair">
          <svg class="icon" width="16" height="16" viewBox="0 0 24 24">
            <path d="M9 4H6a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h3"></path>
            <path d="M14 15l4-4-4-4M18 11H8"></path>
          </svg>
        </button>
      </div>
    </header>
    <main class="shell-main">
      <app-meu-dia />
    </main>
  `,
  styleUrl: '../cuidador-shell/cuidador-shell.component.scss',
})
export class PacienteShellComponent {
  protected readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  sair(): void {
    this.authService.sair();
    this.router.navigateByUrl('/entrar');
  }
}
