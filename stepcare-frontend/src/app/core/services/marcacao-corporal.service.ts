import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';
import { MarcacaoCorporal } from '../models/marcacao-corporal.model';

@Injectable({ providedIn: 'root' })
export class MarcacaoCorporalService {
  private readonly http = inject(HttpClient);

  listarPorPaciente(pacienteId: string): Observable<MarcacaoCorporal[]> {
    return this.http.get<MarcacaoCorporal[]>(`${API_BASE_URL}/pacientes/${pacienteId}/marcacoes-corporais`);
  }

  criar(pacienteId: string, descricao: string, posicaoX: number, posicaoY: number): Observable<MarcacaoCorporal> {
    return this.http.post<MarcacaoCorporal>(`${API_BASE_URL}/pacientes/${pacienteId}/marcacoes-corporais`, {
      descricao,
      posicaoX,
      posicaoY,
    });
  }

  remover(pacienteId: string, id: string): Observable<void> {
    return this.http.delete<void>(`${API_BASE_URL}/pacientes/${pacienteId}/marcacoes-corporais/${id}`);
  }
}
