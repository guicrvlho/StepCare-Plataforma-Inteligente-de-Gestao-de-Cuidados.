import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';
import { StatusTurno, Turno } from '../models/turno.model';

@Injectable({ providedIn: 'root' })
export class TurnoService {
  private readonly http = inject(HttpClient);

  listarPorPaciente(pacienteId: string, status?: StatusTurno): Observable<Turno[]> {
    const params: Record<string, string> = { pacienteId };
    if (status) {
      params['status'] = status;
    }
    return this.http.get<Turno[]>(`${API_BASE_URL}/turnos`, { params });
  }

  abrir(pacienteId: string, resumoAbertura?: string): Observable<Turno> {
    return this.http.post<Turno>(`${API_BASE_URL}/turnos/abrir`, { pacienteId, resumoAbertura });
  }

  fechar(turnoId: string, resumoFechamento?: string): Observable<Turno> {
    return this.http.put<Turno>(`${API_BASE_URL}/turnos/${turnoId}/fechar`, { resumoFechamento });
  }
}
