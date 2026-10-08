import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';
import { CriarEscalaPayload, EscalaTurno } from '../models/escala.model';

@Injectable({ providedIn: 'root' })
export class EscalaService {
  private readonly http = inject(HttpClient);

  listar(filtros?: { cuidadorId?: string; pacienteId?: string; de?: string; ate?: string }): Observable<EscalaTurno[]> {
    const params: Record<string, string> = {};
    if (filtros?.cuidadorId) params['cuidadorId'] = filtros.cuidadorId;
    if (filtros?.pacienteId) params['pacienteId'] = filtros.pacienteId;
    if (filtros?.de) params['de'] = filtros.de;
    if (filtros?.ate) params['ate'] = filtros.ate;
    return this.http.get<EscalaTurno[]>(`${API_BASE_URL}/escalas`, { params });
  }

  criar(payload: CriarEscalaPayload): Observable<EscalaTurno[]> {
    return this.http.post<EscalaTurno[]>(`${API_BASE_URL}/escalas`, payload);
  }

  atualizar(id: string, payload: CriarEscalaPayload): Observable<EscalaTurno> {
    return this.http.put<EscalaTurno>(`${API_BASE_URL}/escalas/${id}`, payload);
  }

  excluir(id: string): Observable<void> {
    return this.http.delete<void>(`${API_BASE_URL}/escalas/${id}`);
  }
}
