import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../api-config';
import { ChecklistItem, ChecklistItemDoTurno } from '../models/checklist.model';

@Injectable({ providedIn: 'root' })
export class ChecklistService {
  private readonly http = inject(HttpClient);

  listarItens(pacienteId: string): Observable<ChecklistItem[]> {
    return this.http.get<ChecklistItem[]>(`${API_BASE_URL}/pacientes/${pacienteId}/checklist`);
  }

  criarItem(pacienteId: string, descricao: string): Observable<ChecklistItem> {
    return this.http.post<ChecklistItem>(`${API_BASE_URL}/pacientes/${pacienteId}/checklist`, { descricao });
  }

  removerItem(itemId: string): Observable<void> {
    return this.http.delete<void>(`${API_BASE_URL}/checklist/itens/${itemId}`);
  }

  doTurno(turnoId: string): Observable<ChecklistItemDoTurno[]> {
    return this.http.get<ChecklistItemDoTurno[]>(`${API_BASE_URL}/turnos/${turnoId}/checklist`);
  }

  marcar(turnoId: string, itemId: string, feito: boolean): Observable<ChecklistItemDoTurno[]> {
    return this.http.put<ChecklistItemDoTurno[]>(`${API_BASE_URL}/turnos/${turnoId}/checklist/${itemId}`, { feito });
  }
}
