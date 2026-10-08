import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { PacienteService } from '../../core/services/paciente.service';
import { DoseService } from '../../core/services/dose.service';
import { CheckinStatus, Paciente } from '../../core/models/paciente.model';
import { DosePendente } from '../../core/models/dose.model';
import { extrairTelefone } from '../../core/utils/telefone.util';
import { ConsentimentoComponent } from '../../shared/consentimento/consentimento.component';

/**
 * "Meu dia": tela simplificada do App do Paciente (login próprio) e do modo autocuidado.
 * Letras e botões grandes: check-in "estou bem", remédios do dia, contatos e SOS.
 */
@Component({
  selector: 'app-meu-dia',
  standalone: true,
  imports: [DatePipe, ConsentimentoComponent],
  templateUrl: './meu-dia.component.html',
  styleUrl: './meu-dia.component.scss',
})
export class MeuDiaComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly pacienteService = inject(PacienteService);
  private readonly doseService = inject(DoseService);

  readonly pacientes = signal<Paciente[]>([]);
  readonly pacienteId = signal<string | null>(null);
  readonly doses = signal<DosePendente[]>([]);
  readonly checkin = signal<CheckinStatus | null>(null);
  readonly carregando = signal(true);
  readonly erro = signal<string | null>(null);
  readonly mensagem = signal<string | null>(null);

  readonly confirmandoSos = signal(false);
  readonly sosEnviado = signal(false);
  readonly fotoPorDose = signal<Record<string, File>>({});

  readonly paciente = computed(() => this.pacientes().find((p) => p.id === this.pacienteId()) ?? null);
  readonly primeiroNome = computed(() => (this.paciente()?.nome ?? this.authService.usuarioAtual()?.nome ?? '').split(' ')[0]);
  readonly telefoneEmergencia = computed(() => extrairTelefone(this.paciente()?.contatoEmergencia ?? null));
  readonly saudacao = computed(() => {
    const hora = new Date().getHours();
    return hora < 12 ? 'Bom dia' : hora < 18 ? 'Boa tarde' : 'Boa noite';
  });
  readonly hoje = new Date();

  ngOnInit(): void {
    this.pacienteService.listar().subscribe({
      next: (pacientes) => {
        this.pacientes.set(pacientes);
        this.carregando.set(false);
        if (pacientes.length > 0) {
          this.selecionar(pacientes[0].id);
        }
      },
      error: () => {
        this.erro.set('Não foi possível carregar seus dados.');
        this.carregando.set(false);
      },
    });
  }

  selecionar(pacienteId: string): void {
    this.pacienteId.set(pacienteId);
    this.sosEnviado.set(false);
    this.recarregar();
  }

  private recarregar(): void {
    const id = this.pacienteId();
    if (!id) {
      return;
    }
    this.doseService.listarPendentesHoje(id).subscribe({ next: (d) => this.doses.set(d), error: () => {} });
    this.pacienteService.checkin(id).subscribe({ next: (c) => this.checkin.set(c), error: () => {} });
  }

  async estouBem(): Promise<void> {
    const id = this.pacienteId();
    if (!id) {
      return;
    }
    try {
      this.checkin.set(await firstValueFrom(this.pacienteService.responderCheckin(id)));
      this.mensagem.set('Obrigado! Sua família foi avisada de que você está bem.');
    } catch {
      this.erro.set('Não foi possível registrar. Tente de novo.');
    }
  }

  escolherFoto(dose: DosePendente, event: Event): void {
    const arquivo = (event.target as HTMLInputElement).files?.[0];
    if (arquivo) {
      this.fotoPorDose.update((m) => ({ ...m, [this.chave(dose)]: arquivo }));
    }
  }

  temFoto(dose: DosePendente): boolean {
    return !!this.fotoPorDose()[this.chave(dose)];
  }

  async tomei(dose: DosePendente): Promise<void> {
    const foto = this.fotoPorDose()[this.chave(dose)] ?? null;
    if (dose.exigeFoto && !foto) {
      this.erro.set(`Tire uma foto do ${dose.medicamentoNome} antes de confirmar.`);
      return;
    }
    this.erro.set(null);
    try {
      await firstValueFrom(
        this.doseService.registrar(dose.medicamentoId, null, dose.horarioPrevisto, dose.atrasada ? 'ATRASADO' : 'OK', foto),
      );
      this.mensagem.set(`Anotado: ${dose.medicamentoNome} tomado.`);
      this.recarregar();
    } catch {
      this.erro.set('Não foi possível registrar o remédio. Tente de novo.');
    }
  }

  async enviarSos(): Promise<void> {
    const id = this.pacienteId();
    if (!id) {
      return;
    }
    try {
      await firstValueFrom(this.pacienteService.sos(id));
      this.confirmandoSos.set(false);
      this.sosEnviado.set(true);
    } catch {
      this.erro.set('Não foi possível enviar o SOS. Ligue para 192 ou para sua família.');
    }
  }

  private chave(dose: DosePendente): string {
    return dose.medicamentoId + dose.horarioPrevisto;
  }
}
