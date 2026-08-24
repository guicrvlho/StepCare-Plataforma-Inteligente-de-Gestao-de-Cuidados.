import { Component, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';

@Component({
  selector: 'app-responsavel-shell',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './responsavel-shell.component.html',
  styleUrl: './responsavel-shell.component.scss',
})
export class ResponsavelShellComponent {
  protected readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly iniciais = computed(() => {
    const nome = this.authService.usuarioAtual()?.nome ?? '';
    return nome
      .split(' ')
      .filter(Boolean)
      .slice(0, 2)
      .map((parte) => parte[0]?.toUpperCase())
      .join('');
  });

  sair(): void {
    this.authService.sair();
    this.router.navigateByUrl('/entrar');
  }
}
