import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';
import { EnvioWhatsapp, Notificacao } from '../models/notificacao.model';

@Injectable({ providedIn: 'root' })
export class NotificacaoService {
  private readonly http = inject(HttpClient);

  listar(since?: string): Observable<Notificacao[]> {
    const params = since ? { since } : undefined;
    return this.http.get<Notificacao[]>(`${API_BASE_URL}/notificacoes`, { params });
  }

  listarEnvios(): Observable<EnvioWhatsapp[]> {
    return this.http.get<EnvioWhatsapp[]>(`${API_BASE_URL}/notificacoes/envios`);
  }

  marcarComoLida(id: string): Observable<void> {
    return this.http.put<void>(`${API_BASE_URL}/notificacoes/${id}/lida`, {});
  }
}
