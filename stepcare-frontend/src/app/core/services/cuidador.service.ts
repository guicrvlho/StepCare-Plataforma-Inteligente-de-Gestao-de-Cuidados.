import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';
import { Usuario } from '../models/usuario.model';
import { ConviteCuidador } from '../models/convite.model';
import { CuidadorPaciente } from '../models/cuidador-paciente.model';

@Injectable({ providedIn: 'root' })
export class CuidadorService {
  private readonly http = inject(HttpClient);

  listarCuidadoresDaFamilia(): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(`${API_BASE_URL}/cuidadores`);
  }

  listarConvites(): Observable<ConviteCuidador[]> {
    return this.http.get<ConviteCuidador[]>(`${API_BASE_URL}/cuidadores/convites`);
  }

  convidar(email: string): Observable<ConviteCuidador> {
    return this.http.post<ConviteCuidador>(`${API_BASE_URL}/cuidadores/convites`, { email });
  }

  criarCuidador(payload: {
    nome: string;
    email: string;
    senha: string;
    telefone?: string | null;
    pacienteIds?: string[];
  }): Observable<Usuario> {
    return this.http.post<Usuario>(`${API_BASE_URL}/cuidadores`, payload);
  }

  listarVinculosDoPaciente(pacienteId: string): Observable<CuidadorPaciente[]> {
    return this.http.get<CuidadorPaciente[]>(`${API_BASE_URL}/pacientes/${pacienteId}/cuidadores`);
  }

  vincular(pacienteId: string, cuidadorId: string): Observable<CuidadorPaciente> {
    return this.http.post<CuidadorPaciente>(`${API_BASE_URL}/pacientes/${pacienteId}/cuidadores`, { cuidadorId });
  }

  desvincular(pacienteId: string, cuidadorId: string): Observable<void> {
    return this.http.delete<void>(`${API_BASE_URL}/pacientes/${pacienteId}/cuidadores/${cuidadorId}`);
  }
}
