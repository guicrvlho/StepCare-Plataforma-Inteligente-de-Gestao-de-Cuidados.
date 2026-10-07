import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { API_BASE_URL } from '../../core/api-config';
import { hojeIso, motivoFormularioInvalido, naoFutura } from '../../core/utils/form.util';
import { OnboardingResponse } from '../../core/models/familia.model';
import { Usuario } from '../../core/models/usuario.model';

type Modo = 'login' | 'cadastro';
type Perfil = 'responsavel' | 'cuidador' | 'paciente';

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

  readonly modo = signal<Modo>('login');
  /** null = tela de escolha "como você vai usar"; depois guarda o perfil escolhido. */
  readonly perfil = signal<Perfil | null>(null);
  readonly carregando = signal(false);
  readonly erro = signal<string | null>(null);
  /** Ainda não há recuperação de senha no backend: o link explica o caminho em vez de não fazer nada. */
  readonly avisoSenha = signal(false);
  readonly hoje = hojeIso();

  readonly formLogin = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    senha: ['', Validators.required],
  });

  readonly formFamilia = this.fb.nonNullable.group({
    familiaNome: ['', Validators.required],
    responsavelNome: ['', Validators.required],
    responsavelEmail: ['', [Validators.required, Validators.email]],
    responsavelTelefone: [''],
    senha: ['', [Validators.required, Validators.minLength(6)]],
  });

  readonly formCuidador = this.fb.nonNullable.group({
    nome: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    telefone: [''],
    senha: ['', [Validators.required, Validators.minLength(6)]],
  });

  readonly formPaciente = this.fb.nonNullable.group({
    nome: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    telefone: [''],
    dataNascimento: ['', [Validators.required, naoFutura]],
    moduloAtivo: ['IDOSO' as 'IDOSO' | 'TEA' | 'AMBOS', Validators.required],
    senha: ['', [Validators.required, Validators.minLength(6)]],
  });

  alternarModo(modo: Modo): void {
    this.modo.set(modo);
    this.perfil.set(null);
    this.erro.set(null);
    this.avisoSenha.set(false);
  }

  escolherPerfil(perfil: Perfil): void {
    this.perfil.set(perfil);
    this.erro.set(null);
  }

  voltarParaPerfis(): void {
    this.perfil.set(null);
    this.erro.set(null);
  }

  async entrar(): Promise<void> {
    if (this.formLogin.invalid) {
      this.erro.set(motivoFormularioInvalido(this.formLogin));
      return;
    }
    this.carregando.set(true);
    this.erro.set(null);
    try {
      const { email, senha } = this.formLogin.getRawValue();
      const usuario = await this.authService.login(email, senha);
      this.redirecionar(usuario.rolePrincipal);
    } catch {
      this.erro.set('E-mail ou senha inválidos.');
    } finally {
      this.carregando.set(false);
    }
  }

  async criarFamilia(): Promise<void> {
    if (this.formFamilia.invalid) {
      this.erro.set(motivoFormularioInvalido(this.formFamilia));
      return;
    }
    await this.executar(async () => {
      const resposta = await firstValueFrom(
        this.http.post<OnboardingResponse>(`${API_BASE_URL}/familias`, this.formFamilia.getRawValue()),
      );
      return this.authService.entrarComoUsuario(resposta.responsavel.id);
    }, 'Não foi possível criar a conta. Verifique se o e-mail já não está cadastrado.');
  }

  async cadastrarCuidador(): Promise<void> {
    if (this.formCuidador.invalid) {
      this.erro.set(motivoFormularioInvalido(this.formCuidador));
      return;
    }
    await this.executar(async () => {
      const usuario = await firstValueFrom(
        this.http.post<Usuario>(`${API_BASE_URL}/cuidadores/auto-cadastro`, this.formCuidador.getRawValue()),
      );
      return this.authService.entrarComoUsuario(usuario.id);
    }, 'Não foi possível criar a conta. Verifique se o e-mail já não está cadastrado.');
  }

  async cadastrarAutocuidado(): Promise<void> {
    if (this.formPaciente.invalid) {
      this.erro.set(motivoFormularioInvalido(this.formPaciente));
      return;
    }
    await this.executar(async () => {
      const resposta = await firstValueFrom(
        this.http.post<OnboardingResponse>(`${API_BASE_URL}/familias/autocuidado`, this.formPaciente.getRawValue()),
      );
      return this.authService.entrarComoUsuario(resposta.responsavel.id);
    }, 'Não foi possível criar a conta. Verifique se o e-mail já não está cadastrado.');
  }

  private async executar(acao: () => Promise<Usuario>, mensagemErro: string): Promise<void> {
    this.carregando.set(true);
    this.erro.set(null);
    try {
      const usuario = await acao();
      this.redirecionar(usuario.rolePrincipal);
    } catch {
      this.erro.set(mensagemErro);
    } finally {
      this.carregando.set(false);
    }
  }

  private redirecionar(role: string): void {
    const destino = role === 'CUIDADOR' ? '/cuidador' : role === 'PACIENTE' ? '/paciente' : '/inicio';
    this.router.navigateByUrl(destino);
  }
}
