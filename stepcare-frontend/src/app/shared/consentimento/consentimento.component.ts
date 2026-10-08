import { Component, OnInit, inject, input, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { firstValueFrom } from 'rxjs';
import {
  ConsentimentoService,
  ConsentimentoStatus,
  FormaConsentimento,
} from '../../core/services/consentimento.service';

const FORMA_LABEL: Record<FormaConsentimento, string> = {
  TITULAR: 'pelo próprio paciente no app',
  TITULAR_PRESENCIAL: 'pelo próprio paciente (registrado pela família)',
  RESPONSAVEL_LEGAL: 'pelo responsável legal',
};

/**
 * Consentimento LGPD dos dados de saúde. modo "familia": o Responsável registra como o consentimento
 * foi colhido. modo "titular": o próprio paciente aceita (App do Paciente / autocuidado).
 */
@Component({
  selector: 'app-consentimento',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './consentimento.component.html',
  styleUrl: './consentimento.component.scss',
})
export class ConsentimentoComponent implements OnInit {
  private readonly consentimentoService = inject(ConsentimentoService);

  readonly pacienteId = input.required<string>();
  readonly nomePaciente = input('o paciente');
  readonly modo = input<'familia' | 'titular'>('familia');

  readonly status = signal<ConsentimentoStatus | null>(null);
  readonly verTermo = signal(false);
  readonly erro = signal<string | null>(null);

  ngOnInit(): void {
    this.consentimentoService.status(this.pacienteId()).subscribe({
      next: (s) => this.status.set(s),
      error: () => {},
    });
  }

  formaLabel(forma: FormaConsentimento | null): string {
    return forma ? FORMA_LABEL[forma] : '';
  }

  async registrar(forma: FormaConsentimento): Promise<void> {
    this.erro.set(null);
    try {
      this.status.set(await firstValueFrom(this.consentimentoService.registrar(this.pacienteId(), forma)));
    } catch (e) {
      this.erro.set((e as { error?: { message?: string } }).error?.message ?? 'Não foi possível registrar o consentimento.');
    }
  }

  async revogar(): Promise<void> {
    try {
      this.status.set(await firstValueFrom(this.consentimentoService.revogar(this.pacienteId())));
    } catch {
      this.erro.set('Não foi possível revogar.');
    }
  }
}
