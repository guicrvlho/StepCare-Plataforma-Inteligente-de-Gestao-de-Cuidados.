import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';
import { RegistrarSinalPayload, SinalVital } from '../models/sinal-vital.model';

@Injectable({ providedIn: 'root' })
export class SinalVitalService {
  private readonly http = inject(HttpClient);

  listar(pacienteId: string, dias = 30): Observable<SinalVital[]> {
    return this.http.get<SinalVital[]>(`${API_BASE_URL}/pacientes/${pacienteId}/sinais`, { params: { dias } });
  }

  registrar(pacienteId: string, payload: RegistrarSinalPayload): Observable<SinalVital> {
    return this.http.post<SinalVital>(`${API_BASE_URL}/pacientes/${pacienteId}/sinais`, payload);
  }
}
