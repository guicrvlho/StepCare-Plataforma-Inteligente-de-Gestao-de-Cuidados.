import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { PacienteService } from '../../core/services/paciente.service';
import { TurnoService } from '../../core/services/turno.service';
import { DoseService } from '../../core/services/dose.service';
import { OcorrenciaService } from '../../core/services/ocorrencia.service';
import { ChecklistService } from '../../core/services/checklist.service';
import { ChecklistItemDoTurno } from '../../core/models/checklist.model';
import { SinaisVitaisComponent } from '../../shared/sinais-vitais/sinais-vitais.component';
import { Paciente } from '../../core/models/paciente.model';
import { Turno } from '../../core/models/turno.model';
import { DosePendente, StatusDose } from '../../core/models/dose.model';
import { GravidadeOcorrencia, TipoOcorrencia } from '../../core/models/ocorrencia.model';

@Component({
  selector: 'app-cuidador-painel',
  standalone: true,
  imports: [ReactiveFormsModule, DatePipe, SinaisVitaisComponent],
  templateUrl: './cuidador-painel.component.html',
  styleUrl: './cuidador-painel.component.scss',
})
export class CuidadorPainelComponent implements OnInit {
  protected readonly authService = inject(AuthService);
  private readonly pacienteService = inject(PacienteService);
  private readonly turnoService = inject(TurnoService);
  private readonly doseService = inject(DoseService);
  private readonly ocorrenciaService = inject(OcorrenciaService);
  private readonly fb = inject(FormBuilder);

  readonly pacientes = signal<Paciente[]>([]);
  readonly pacienteSelecionadoId = signal<string | null>(null);
  readonly turnoAberto = signal<Turno | null>(null);
  readonly dosesPendentes = signal<DosePendente[]>([]);

  readonly carregandoPacientes = signal(true);
  readonly carregandoTurno = signal(false);
  readonly erro = signal<string | null>(null);
  readonly mensagem = signal<string | null>(null);

  readonly doseEmConfirmacao = signal<DosePendente | null>(null);
  readonly mostrarFormOcorrencia = signal(false);

  readonly formResumoAbertura = this.fb.nonNullable.group({ resumo: [''] });
  /** Passagem de plantão preenchida ao fechar o turno. */
  readonly formPassagem = this.fb.nonNullable.group({
    feito: ['', Validators.required],
    pendencias: [''],
    recado: [''],
  });
  /** Passagem do turno anterior, mostrada antes de abrir o próximo. */
  readonly ultimaPassagem = signal<Turno | null>(null);

  /** Rotina do turno definida pelo Responsável; o cuidador marca o que fez. */
  private readonly checklistService = inject(ChecklistService);
  readonly rotina = signal<ChecklistItemDoTurno[]>([]);
  readonly rotinaFeitos = computed(() => this.rotina().filter((i) => i.feito).length);

  async marcarRotina(item: ChecklistItemDoTurno): Promise<void> {
    const turno = this.turnoAberto();
    if (!turno) {
      return;
    }
    try {
      this.rotina.set(await firstValueFrom(this.checklistService.marcar(turno.id, item.itemId, !item.feito)));
    } catch {
      this.erro.set('Não foi possível atualizar a rotina.');
    }
  }

  readonly formDose = this.fb.nonNullable.group({
    status: ['OK' as StatusDose, Validators.required],
    foto: [null as File | null],
  });

  readonly formOcorrencia = this.fb.nonNullable.group({
    tipo: ['OUTRO' as TipoOcorrencia, Validators.required],
    descricao: ['', Validators.required],
    gravidade: ['BAIXA' as GravidadeOcorrencia, Validators.required],
    foto: [null as File | null],
  });

  readonly pacienteSelecionado = computed(
    () => this.pacientes().find((p) => p.id === this.pacienteSelecionadoId()) ?? null,
  );

  ngOnInit(): void {
    this.pacienteService.listar().subscribe({
      next: (pacientes) => {
        this.pacientes.set(pacientes);
        this.carregandoPacientes.set(false);
        if (pacientes.length === 1) {
          this.selecionarPaciente(pacientes[0].id);
        }
      },
      error: () => {
        this.erro.set('Não foi possível carregar seus pacientes.');
        this.carregandoPacientes.set(false);
      },
    });
  }

  selecionarPaciente(pacienteId: string): void {
    this.pacienteSelecionadoId.set(pacienteId);
    this.turnoAberto.set(null);
    this.dosesPendentes.set([]);
    this.doseEmConfirmacao.set(null);
    this.mostrarFormOcorrencia.set(false);
    this.erro.set(null);
    this.mensagem.set(null);
    this.carregarTurnoEDoses(pacienteId);
  }

  private carregarTurnoEDoses(pacienteId: string): void {
    this.carregandoTurno.set(true);
    Promise.all([
      firstValueFrom(this.turnoService.listarPorPaciente(pacienteId, 'ABERTO')),
      firstValueFrom(this.doseService.listarPendentesHoje(pacienteId)),
      firstValueFrom(this.turnoService.ultimaPassagem(pacienteId)).catch(() => null),
    ])
      .then(async ([turnos, pendentes, passagem]) => {
        const turno = turnos[0] ?? null;
        this.turnoAberto.set(turno);
        this.dosesPendentes.set(pendentes);
        this.ultimaPassagem.set(passagem);
        this.rotina.set(turno ? await firstValueFrom(this.checklistService.doTurno(turno.id)).catch(() => []) : []);
      })
      .catch(() => this.erro.set('Não foi possível carregar o turno/doses deste paciente.'))
      .finally(() => this.carregandoTurno.set(false));
  }

  async abrirTurno(): Promise<void> {
    const pacienteId = this.pacienteSelecionadoId();
    if (!pacienteId) {
      return;
    }
    this.erro.set(null);
    try {
      const resumo = this.formResumoAbertura.getRawValue().resumo || undefined;
      await firstValueFrom(this.turnoService.abrir(pacienteId, resumo));
      this.formResumoAbertura.reset();
      this.carregarTurnoEDoses(pacienteId);
    } catch {
      this.erro.set('Não foi possível abrir o turno (já pode existir um turno aberto para este paciente).');
    }
  }

  async fecharTurno(): Promise<void> {
    const turno = this.turnoAberto();
    const pacienteId = this.pacienteSelecionadoId();
    if (!turno || !pacienteId) {
      return;
    }
    if (this.formPassagem.invalid) {
      this.formPassagem.markAllAsTouched();
      this.erro.set('Conte o que foi feito no plantão antes de fechar o turno.');
      return;
    }
    this.erro.set(null);
    try {
      await firstValueFrom(this.turnoService.fechar(turno.id, this.formPassagem.getRawValue()));
      this.formPassagem.reset();
      this.mensagem.set('Turno fechado e passagem de plantão registrada.');
      this.carregarTurnoEDoses(pacienteId);
    } catch {
      this.erro.set('Não foi possível fechar o turno.');
    }
  }

  iniciarConfirmacaoDose(dose: DosePendente): void {
    this.doseEmConfirmacao.set(dose);
    this.formDose.reset({ status: 'OK', foto: null });
    this.mensagem.set(null);
  }

  cancelarConfirmacaoDose(): void {
    this.doseEmConfirmacao.set(null);
  }

  onFotoDoseSelecionada(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.formDose.patchValue({ foto: input.files?.[0] ?? null });
  }

  async confirmarDose(): Promise<void> {
    const dose = this.doseEmConfirmacao();
    const turno = this.turnoAberto();
    const pacienteId = this.pacienteSelecionadoId();
    if (!dose || !turno || !pacienteId || this.formDose.invalid) {
      return;
    }

    const valores = this.formDose.getRawValue();
    const administrada = valores.status === 'OK' || valores.status === 'ATRASADO';
    if (administrada && dose.exigeFoto && !valores.foto) {
      this.erro.set('Este medicamento exige foto para confirmar a dose.');
      return;
    }

    this.erro.set(null);
    try {
      await firstValueFrom(
        this.doseService.registrar(dose.medicamentoId, turno.id, dose.horarioPrevisto, valores.status, valores.foto),
      );
      this.mensagem.set(`Dose de ${dose.medicamentoNome} registrada.`);
      this.doseEmConfirmacao.set(null);
      this.carregarTurnoEDoses(pacienteId);
    } catch {
      this.erro.set('Não foi possível registrar a dose (pode já ter sido confirmada por outro cuidador).');
    }
  }

  onFotoOcorrenciaSelecionada(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.formOcorrencia.patchValue({ foto: input.files?.[0] ?? null });
  }

  async registrarOcorrencia(): Promise<void> {
    const turno = this.turnoAberto();
    const pacienteId = this.pacienteSelecionadoId();
    if (!turno || !pacienteId || this.formOcorrencia.invalid) {
      return;
    }
    const valores = this.formOcorrencia.getRawValue();
    this.erro.set(null);
    try {
      await firstValueFrom(
        this.ocorrenciaService.registrar(
          pacienteId,
          turno.id,
          valores.tipo,
          valores.descricao,
          valores.gravidade,
          valores.foto,
        ),
      );
      this.mensagem.set('Ocorrência registrada.');
      this.formOcorrencia.reset({ tipo: 'OUTRO', gravidade: 'BAIXA', foto: null });
      this.mostrarFormOcorrencia.set(false);
    } catch {
      this.erro.set('Não foi possível registrar a ocorrência.');
    }
  }
}
