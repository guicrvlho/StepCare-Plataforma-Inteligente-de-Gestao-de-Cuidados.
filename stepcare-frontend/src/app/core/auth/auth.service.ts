import { Injectable, computed, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { Usuario } from '../models/usuario.model';
import { API_BASE_URL } from '../api-config';

export const DEBUG_USUARIO_ID_KEY = 'stepcare_debug_usuario_id';

/**
 * Sessão simulada enquanto o Keycloak não está integrado: guarda o id do usuário no localStorage
 * e o authInterceptor o envia em todo request via o header X-Debug-Usuario-Id, que o
 * DevAuthenticationFilter do backend espera (ver SecurityConfig no backend).
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly usuarioAtualSignal = signal<Usuario | null>(null);

  readonly usuarioAtual = this.usuarioAtualSignal.asReadonly();
  readonly autenticado = computed(() => this.usuarioAtualSignal() !== null);

  constructor(private readonly http: HttpClient) {}

  get usuarioId(): string | null {
    return localStorage.getItem(DEBUG_USUARIO_ID_KEY);
  }

  async entrarComoUsuario(usuarioId: string): Promise<Usuario> {
    localStorage.setItem(DEBUG_USUARIO_ID_KEY, usuarioId);
    const usuario = await firstValueFrom(this.http.get<Usuario>(`${API_BASE_URL}/usuarios/me`));
    this.usuarioAtualSignal.set(usuario);
    return usuario;
  }

  async login(email: string, senha: string): Promise<Usuario> {
    const usuario = await firstValueFrom(
      this.http.post<Usuario>(`${API_BASE_URL}/auth/login`, { email, senha }),
    );
    return this.entrarComoUsuario(usuario.id);
  }

  /** Atualiza o telefone do usuário logado (destino dos alertas pelo WhatsApp). */
  async atualizarTelefone(telefone: string): Promise<Usuario> {
    const usuario = await firstValueFrom(
      this.http.put<Usuario>(`${API_BASE_URL}/usuarios/me/telefone`, { telefone }),
    );
    this.usuarioAtualSignal.set(usuario);
    return usuario;
  }

  async restaurarSessao(): Promise<Usuario | null> {
    if (this.usuarioAtualSignal()) {
      return this.usuarioAtualSignal();
    }
    if (!this.usuarioId) {
      return null;
    }
    try {
      const usuario = await firstValueFrom(this.http.get<Usuario>(`${API_BASE_URL}/usuarios/me`));
      this.usuarioAtualSignal.set(usuario);
      return usuario;
    } catch {
      this.sair();
      return null;
    }
  }

  sair(): void {
    localStorage.removeItem(DEBUG_USUARIO_ID_KEY);
    this.usuarioAtualSignal.set(null);
  }
}
