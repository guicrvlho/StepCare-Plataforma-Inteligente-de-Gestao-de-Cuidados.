import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';
import { Notificacao } from '../models/notificacao.model';

@Injectable({ providedIn: 'root' })
export class NotificacaoService {
  private readonly http = inject(HttpClient);

  listar(since?: string): Observable<Notificacao[]> {
    const params = since ? { since } : undefined;
    return this.http.get<Notificacao[]>(`${API_BASE_URL}/notificacoes`, { params });
  }

  marcarComoLida(id: string): Observable<void> {
    return this.http.put<void>(`${API_BASE_URL}/notificacoes/${id}/lida`, {});
  }
}
