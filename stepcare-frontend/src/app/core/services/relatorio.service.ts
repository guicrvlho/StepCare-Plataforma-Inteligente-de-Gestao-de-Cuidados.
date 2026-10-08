import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';

export interface FraseResumo {
  texto: string;
  categoria: 'MEDICACAO' | 'OCORRENCIA' | 'SINAL' | 'TURNO' | 'CHECKIN';
  /** Registro de origem (ex.: "DOSE:uuid"); null em frases agregadas. */
  referencia: string | null;
}

export interface ResumoDia {
  data: string;
  pacienteNome: string;
  frases: FraseResumo[];
}

export interface Relatorio {
  pacienteNome: string;
  de: string;
  ate: string;
  adesao: { medicamento: string; esperadas: number; tomadas: number; atrasadas: number; puladas: number }[];
  sinais: { quando: string; tipo: string; valor: string; foraDaFaixa: boolean }[];
  ocorrencias: { quando: string; tipo: string; gravidade: string; descricao: string | null; registradoPor: string }[];
  turnos: { cuidador: string; inicio: string; fim: string | null; horas: number; pendencias: string | null }[];
  alergias: string | null;
  medicoResponsavel: string | null;
}

@Injectable({ providedIn: 'root' })
export class RelatorioService {
  private readonly http = inject(HttpClient);

  resumoDia(pacienteId: string, data?: string): Observable<ResumoDia> {
    const params: Record<string, string> = data ? { data } : {};
    return this.http.get<ResumoDia>(`${API_BASE_URL}/pacientes/${pacienteId}/resumo-dia`, { params });
  }

  relatorio(pacienteId: string, dias: number): Observable<Relatorio> {
    return this.http.get<Relatorio>(`${API_BASE_URL}/pacientes/${pacienteId}/relatorio`, { params: { dias } });
  }
}
