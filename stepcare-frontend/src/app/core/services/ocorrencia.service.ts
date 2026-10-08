import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';
import { GravidadeOcorrencia, Ocorrencia, TipoOcorrencia } from '../models/ocorrencia.model';

@Injectable({ providedIn: 'root' })
export class OcorrenciaService {
  private readonly http = inject(HttpClient);

  listarPorPaciente(pacienteId: string): Observable<Ocorrencia[]> {
    return this.http.get<Ocorrencia[]>(`${API_BASE_URL}/pacientes/${pacienteId}/ocorrencias`);
  }

  registrar(
    pacienteId: string,
    /** null para registro fora de turno (Responsável ou autocuidado). */
    turnoId: string | null,
    tipo: TipoOcorrencia,
    descricao: string,
    gravidade: GravidadeOcorrencia,
    foto: File | null,
  ): Observable<Ocorrencia> {
    const formData = new FormData();
    formData.append(
      'dados',
      new Blob([JSON.stringify({ pacienteId, turnoId, tipo, descricao, gravidade })], { type: 'application/json' }),
    );
    if (foto) {
      formData.append('foto', foto);
    }
    return this.http.post<Ocorrencia>(`${API_BASE_URL}/ocorrencias`, formData);
  }
}
