import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';
import { DosePendente, DoseRegistro, StatusDose } from '../models/dose.model';

@Injectable({ providedIn: 'root' })
export class DoseService {
  private readonly http = inject(HttpClient);

  listarPendentesHoje(pacienteId: string): Observable<DosePendente[]> {
    return this.http.get<DosePendente[]>(`${API_BASE_URL}/pacientes/${pacienteId}/doses/pendentes`);
  }

  listarPorTurno(turnoId: string): Observable<DoseRegistro[]> {
    return this.http.get<DoseRegistro[]>(`${API_BASE_URL}/turnos/${turnoId}/doses`);
  }

  registrar(
    medicamentoId: string,
    /** null quando o próprio paciente (ou o Responsável) confirma fora de um turno. */
    turnoId: string | null,
    horarioPrevisto: string,
    status: StatusDose,
    foto: File | null,
  ): Observable<DoseRegistro> {
    const formData = new FormData();
    formData.append(
      'dados',
      new Blob([JSON.stringify({ medicamentoId, turnoId, horarioPrevisto, status })], { type: 'application/json' }),
    );
    if (foto) {
      formData.append('foto', foto);
    }
    return this.http.post<DoseRegistro>(`${API_BASE_URL}/doses`, formData);
  }
}
