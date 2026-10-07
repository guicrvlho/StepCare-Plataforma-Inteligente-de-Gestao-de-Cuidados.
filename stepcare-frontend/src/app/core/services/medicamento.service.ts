import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';
import { CategoriaMedicamento, Estoque, Medicamento } from '../models/medicamento.model';

export interface MedicamentoPayload {
  nome: string;
  dosagem: string;
  via?: string | null;
  categoria: CategoriaMedicamento;
  horarios: string[];
  exigeFoto: boolean;
  quantidadeInicial: number;
  quantidadeMinimaAlerta: number;
  unidade: string;
}

export interface AtualizarMedicamentoPayload {
  nome: string;
  dosagem: string;
  via?: string | null;
  categoria: CategoriaMedicamento;
  horarios: string[];
  exigeFoto: boolean;
}

@Injectable({ providedIn: 'root' })
export class MedicamentoService {
  private readonly http = inject(HttpClient);

  listarPorPaciente(pacienteId: string): Observable<Medicamento[]> {
    return this.http.get<Medicamento[]>(`${API_BASE_URL}/pacientes/${pacienteId}/medicamentos`);
  }

  criar(pacienteId: string, payload: MedicamentoPayload): Observable<Medicamento> {
    return this.http.post<Medicamento>(`${API_BASE_URL}/pacientes/${pacienteId}/medicamentos`, payload);
  }

  inativar(id: string): Observable<void> {
    return this.http.delete<void>(`${API_BASE_URL}/medicamentos/${id}`);
  }

  atualizar(id: string, payload: AtualizarMedicamentoPayload): Observable<Medicamento> {
    return this.http.put<Medicamento>(`${API_BASE_URL}/medicamentos/${id}`, payload);
  }

  atualizarEstoque(id: string, quantidadeAtual: number, quantidadeMinimaAlerta: number): Observable<Estoque> {
    return this.http.put<Estoque>(`${API_BASE_URL}/medicamentos/${id}/estoque`, {
      quantidadeAtual,
      quantidadeMinimaAlerta,
    });
  }
}
