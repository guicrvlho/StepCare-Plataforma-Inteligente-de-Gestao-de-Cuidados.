import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { CuidadorPainelComponent } from '../../features/cuidador-painel/cuidador-painel.component';

@Component({
  selector: 'app-cuidador-shell',
  standalone: true,
  imports: [CuidadorPainelComponent],
  templateUrl: './cuidador-shell.component.html',
  styleUrl: './cuidador-shell.component.scss',
})
export class CuidadorShellComponent {
  protected readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  sair(): void {
    this.authService.sair();
    this.router.navigateByUrl('/entrar');
  }
}
