import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { API_BASE_URL } from '../../core/api-config';
import { OnboardingResponse } from '../../core/models/familia.model';

@Component({
  selector: 'app-entrar',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './entrar.component.html',
  styleUrl: './entrar.component.scss',
})
export class EntrarComponent {
  private readonly fb = inject(FormBuilder);
  private readonly http = inject(HttpClient);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly modo = signal<'sessao' | 'familia'>('sessao');
  readonly carregando = signal(false);
  readonly erro = signal<string | null>(null);

  readonly formSessao = this.fb.nonNullable.group({
    usuarioId: ['', Validators.required],
  });

  readonly formFamilia = this.fb.nonNullable.group({
    familiaNome: ['', Validators.required],
    responsavelNome: ['', Validators.required],
    responsavelEmail: ['', [Validators.required, Validators.email]],
    responsavelTelefone: [''],
  });

  alternarModo(modo: 'sessao' | 'familia'): void {
    this.modo.set(modo);
    this.erro.set(null);
  }

  async entrarComSessao(): Promise<void> {
    if (this.formSessao.invalid) {
      return;
    }
    this.carregando.set(true);
    this.erro.set(null);
    try {
      const usuario = await this.authService.entrarComoUsuario(this.formSessao.getRawValue().usuarioId);
      this.redirecionar(usuario.rolePrincipal);
    } catch {
      this.erro.set('Não foi possível entrar com este ID de usuário. Confira se ele existe no backend.');
    } finally {
      this.carregando.set(false);
    }
  }

  async criarFamilia(): Promise<void> {
    if (this.formFamilia.invalid) {
      return;
    }
    this.carregando.set(true);
    this.erro.set(null);
    try {
      const resposta = await firstValueFrom(
        this.http.post<OnboardingResponse>(`${API_BASE_URL}/familias`, this.formFamilia.getRawValue()),
      );
      const usuario = await this.authService.entrarComoUsuario(resposta.responsavel.id);
      this.redirecionar(usuario.rolePrincipal);
    } catch {
      this.erro.set('Não foi possível criar a família. Verifique se o e-mail já não está cadastrado.');
    } finally {
      this.carregando.set(false);
    }
  }

  private redirecionar(role: string): void {
    const destino = role === 'CUIDADOR' ? '/cuidador' : role === 'PACIENTE' ? '/paciente' : '/responsavel';
    this.router.navigateByUrl(destino);
  }
}
