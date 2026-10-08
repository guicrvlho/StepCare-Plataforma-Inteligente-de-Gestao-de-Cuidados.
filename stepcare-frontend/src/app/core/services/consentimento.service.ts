import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';

export type FormaConsentimento = 'TITULAR' | 'TITULAR_PRESENCIAL' | 'RESPONSAVEL_LEGAL';

export interface ConsentimentoStatus {
  vigente: boolean;
  versaoTermo: string | null;
  versaoAtual: string;
  forma: FormaConsentimento | null;
  registradoPorNome: string | null;
  registradoEm: string | null;
  desatualizado: boolean;
}

@Injectable({ providedIn: 'root' })
export class ConsentimentoService {
  private readonly http = inject(HttpClient);

  status(pacienteId: string): Observable<ConsentimentoStatus> {
    return this.http.get<ConsentimentoStatus>(`${API_BASE_URL}/pacientes/${pacienteId}/consentimento`);
  }

  registrar(pacienteId: string, forma: FormaConsentimento): Observable<ConsentimentoStatus> {
    return this.http.post<ConsentimentoStatus>(`${API_BASE_URL}/pacientes/${pacienteId}/consentimento`, { forma });
  }

  revogar(pacienteId: string): Observable<ConsentimentoStatus> {
    return this.http.delete<ConsentimentoStatus>(`${API_BASE_URL}/pacientes/${pacienteId}/consentimento`);
  }
}
