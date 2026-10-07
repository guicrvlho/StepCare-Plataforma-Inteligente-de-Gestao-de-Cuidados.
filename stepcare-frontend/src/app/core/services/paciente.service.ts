import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';
import { ModuloAtivo, Paciente } from '../models/paciente.model';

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
}
