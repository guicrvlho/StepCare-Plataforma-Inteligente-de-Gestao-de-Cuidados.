import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';
import { CheckinStatus, ModuloAtivo, Paciente } from '../models/paciente.model';

export interface PacientePayload {
  nome: string;
  dataNascimento: string;
  moduloAtivo: ModuloAtivo;
  fotoUrl?: string | null;
  alergias?: string | null;
  fobias?: string | null;
  contatoEmergencia?: string | null;
  medicoResponsavel?: string | null;
}

@Injectable({ providedIn: 'root' })
export class PacienteService {
  private readonly http = inject(HttpClient);

  listar(): Observable<Paciente[]> {
    return this.http.get<Paciente[]>(`${API_BASE_URL}/pacientes`);
  }

  buscar(id: string): Observable<Paciente> {
    return this.http.get<Paciente>(`${API_BASE_URL}/pacientes/${id}`);
  }

  criar(payload: PacientePayload): Observable<Paciente> {
    return this.http.post<Paciente>(`${API_BASE_URL}/pacientes`, payload);
  }

  atualizar(id: string, payload: PacientePayload): Observable<Paciente> {
    return this.http.put<Paciente>(`${API_BASE_URL}/pacientes/${id}`, payload);
  }

  inativar(id: string): Observable<void> {
    return this.http.delete<void>(`${API_BASE_URL}/pacientes/${id}`);
  }

  /** Cria o login próprio do paciente para o App do Paciente. */
  criarAcesso(id: string, email: string, senha: string): Observable<Paciente> {
    return this.http.post<Paciente>(`${API_BASE_URL}/pacientes/${id}/acesso`, { email, senha });
  }

  sos(id: string, mensagem?: string): Observable<unknown> {
    return this.http.post(`${API_BASE_URL}/pacientes/${id}/sos`, { mensagem: mensagem ?? null });
  }

  checkin(id: string): Observable<CheckinStatus> {
    return this.http.get<CheckinStatus>(`${API_BASE_URL}/pacientes/${id}/checkin`);
  }

  configurarCheckin(id: string, ativo: boolean, horario: string | null): Observable<CheckinStatus> {
    return this.http.put<CheckinStatus>(`${API_BASE_URL}/pacientes/${id}/checkin`, { ativo, horario });
  }

  responderCheckin(id: string): Observable<CheckinStatus> {
    return this.http.post<CheckinStatus>(`${API_BASE_URL}/pacientes/${id}/checkin`, {});
  }
}
