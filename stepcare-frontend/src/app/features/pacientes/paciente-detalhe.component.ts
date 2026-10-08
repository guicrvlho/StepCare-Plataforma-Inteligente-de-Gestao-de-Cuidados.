import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { PacienteService } from '../../core/services/paciente.service';
import { MedicamentoService } from '../../core/services/medicamento.service';
import { CuidadorService } from '../../core/services/cuidador.service';
import { TurnoService } from '../../core/services/turno.service';
import { DoseService } from '../../core/services/dose.service';
import { OcorrenciaService } from '../../core/services/ocorrencia.service';
import { Paciente } from '../../core/models/paciente.model';
import { Medicamento } from '../../core/models/medicamento.model';
import { CuidadorPaciente } from '../../core/models/cuidador-paciente.model';
import { Usuario } from '../../core/models/usuario.model';
import { Turno } from '../../core/models/turno.model';
import { DosePendente } from '../../core/models/dose.model';
import { GravidadeOcorrencia, Ocorrencia, TipoOcorrencia } from '../../core/models/ocorrencia.model';
import { calcularIdade, formatarDataCurta, formatarDataHora, horaCurta } from '../../core/utils/data.util';
import { extrairTelefone } from '../../core/utils/telefone.util';
import { TIPO_OCORRENCIA_LABEL, GRAVIDADE_COR } from '../../core/utils/ocorrencia.util';
import { ConfirmModalComponent } from '../../shared/confirm-modal/confirm-modal.component';
import { RotinaPacienteComponent } from '../../shared/rotina-paciente/rotina-paciente.component';
import { SinaisVitaisComponent } from '../../shared/sinais-vitais/sinais-vitais.component';
import { AppPacienteConfigComponent } from '../../shared/app-paciente-config/app-paciente-config.component';
import { ConsentimentoComponent } from '../../shared/consentimento/consentimento.component';
import { ResumoDiaComponent } from '../../shared/resumo-dia/resumo-dia.component';

@Component({
  selector: 'app-paciente-detalhe',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, ConfirmModalComponent, RotinaPacienteComponent, SinaisVitaisComponent, AppPacienteConfigComponent, ConsentimentoComponent, ResumoDiaComponent],
  templateUrl: './paciente-detalhe.component.html',
  styleUrl: './paciente-detalhe.component.scss',
})
export class PacienteDetalheComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly authService = inject(AuthService);
  private readonly pacienteService = inject(PacienteService);
  private readonly medicamentoService = inject(MedicamentoService);
  private readonly cuidadorService = inject(CuidadorService);
  private readonly turnoService = inject(TurnoService);
  private readonly doseService = inject(DoseService);
  private readonly ocorrenciaService = inject(OcorrenciaService);
  private readonly fb = inject(FormBuilder);

  private pacienteId!: string;

  protected readonly tipoOcorrenciaLabel = TIPO_OCORRENCIA_LABEL;
  protected readonly tiposOcorrencia: TipoOcorrencia[] = ['CRISE', 'RECUSA_ALIMENTO', 'FEBRE', 'HUMOR', 'QUEDA', 'OUTRO'];
  protected readonly horaCurta = horaCurta;

  readonly paciente = signal<Paciente | null>(null);
  readonly medicamentos = signal<Medicamento[]>([]);
  readonly vinculos = signal<CuidadorPaciente[]>([]);
  readonly cuidadoresDaFamilia = signal<Usuario[]>([]);
  readonly turnoAberto = signal<Turno | null>(null);
  readonly dosesPendentes = signal<DosePendente[]>([]);
  readonly ocorrencias = signal<Ocorrencia[]>([]);

  readonly carregando = signal(true);
  readonly erro = signal<string | null>(null);
  readonly acaoErro = signal<string | null>(null);

  readonly mostrarFormVinculo = signal(false);
  readonly mostrarFormOcorrencia = signal(false);

  readonly medicamentoParaRemover = signal<Medicamento | null>(null);
  readonly cuidadorParaDesvincular = signal<CuidadorPaciente | null>(null);
  readonly confirmandoExclusaoPaciente = signal(false);

  readonly formVinculo = this.fb.nonNullable.group({
    cuidadorId: ['', Validators.required],
  });

  readonly formOcorrencia = this.fb.nonNullable.group({
    tipo: ['OUTRO' as TipoOcorrencia, Validators.required],
    gravidade: ['BAIXA' as GravidadeOcorrencia, Validators.required],
    descricao: [''],
  });

  protected readonly idade = computed(() => {
    const paciente = this.paciente();
    return paciente ? calcularIdade(paciente.dataNascimento) : null;
  });

  protected readonly nascimentoFormatado = computed(() => {
    const paciente = this.paciente();
    return paciente ? formatarDataCurta(paciente.dataNascimento) : '';
  });

  protected readonly emAtendimento = computed(() => this.turnoAberto() !== null);

  protected readonly telefoneEmergencia = computed(() => extrairTelefone(this.paciente()?.contatoEmergencia ?? null));

  protected readonly tags = computed(() => {
    const paciente = this.paciente();
    if (!paciente) {
      return [];
    }
    const lista: { texto: string; cor: string }[] = [];
    if (paciente.alergias?.trim()) {
      lista.push({ texto: `Alergia: ${paciente.alergias.trim()}`, cor: 'red' });
    }
    if (paciente.fobias?.trim()) {
      lista.push({ texto: `Fobia: ${paciente.fobias.trim()}`, cor: 'amber' });
    }
    return lista;
  });

  protected readonly cuidadoresDisponiveis = computed(() => {
    const vinculadosIds = new Set(this.vinculos().map((v) => v.cuidadorId));
    return this.cuidadoresDaFamilia().filter((c) => !vinculadosIds.has(c.id));
  });

  protected readonly turnoResumo = computed(() => {
    const turno = this.turnoAberto();
    if (!turno) {
      return null;
    }
    return {
      cuidadorNome: turno.cuidadorNome,
      inicioFormatado: formatarDataHora(turno.inicio),
      resumoAbertura: turno.resumoAbertura,
    };
  });

  protected readonly medicacoesHoje = computed(() =>
    [...this.dosesPendentes()]
      .sort((a, b) => a.horarioPrevisto.localeCompare(b.horarioPrevisto))
      .map((d) => ({
        hora: horaCurta(d.horarioPrevisto),
        nome: d.medicamentoNome,
        detalhe: d.exigeFoto ? 'Requer foto na aplicação' : 'Confirmação simples',
        status: d.atrasada ? 'atrasada' : 'idle',
        label: d.atrasada ? 'Atrasada' : 'Prevista',
        medicamentoId: d.medicamentoId,
        horarioPrevisto: d.horarioPrevisto,
        exigeFoto: d.exigeFoto,
      })),
  );

  protected readonly ocorrenciasRecentes = computed(() =>
    [...this.ocorrencias()]
      .sort((a, b) => new Date(b.criadoEm).getTime() - new Date(a.criadoEm).getTime())
      .slice(0, 5)
      .map((o) => ({
        cor: GRAVIDADE_COR[o.gravidade],
        titulo: TIPO_OCORRENCIA_LABEL[o.tipo],
        descricao: o.descricao?.trim() || null,
        quando: formatarDataHora(o.criadoEm),
      })),
  );

  ngOnInit(): void {
    this.pacienteId = this.route.snapshot.paramMap.get('id')!;
    this.carregarTudo();
  }

  private carregarTudo(): void {
    this.carregando.set(true);
    this.erro.set(null);
    Promise.all([
      firstValueFrom(this.pacienteService.buscar(this.pacienteId)),
      firstValueFrom(this.medicamentoService.listarPorPaciente(this.pacienteId)),
      firstValueFrom(this.cuidadorService.listarVinculosDoPaciente(this.pacienteId)),
      firstValueFrom(this.cuidadorService.listarCuidadoresDaFamilia()),
      firstValueFrom(this.turnoService.listarPorPaciente(this.pacienteId, 'ABERTO')),
      firstValueFrom(this.doseService.listarPendentesHoje(this.pacienteId)),
      firstValueFrom(this.ocorrenciaService.listarPorPaciente(this.pacienteId)),
    ])
      .then(([paciente, medicamentos, vinculos, cuidadores, turnos, dosesPendentes, ocorrencias]) => {
        this.paciente.set(paciente);
        this.medicamentos.set(medicamentos);
        this.vinculos.set(vinculos);
        this.cuidadoresDaFamilia.set(cuidadores);
        this.turnoAberto.set(turnos[0] ?? null);
        this.dosesPendentes.set(dosesPendentes);
        this.ocorrencias.set(ocorrencias);
      })
      .catch(() => this.erro.set('Não foi possível carregar os dados do paciente.'))
      .finally(() => this.carregando.set(false));
  }

  async confirmarRemocaoMedicamento(): Promise<void> {
    const m = this.medicamentoParaRemover();
    if (!m) return;
    this.acaoErro.set(null);
    try {
      await firstValueFrom(this.medicamentoService.inativar(m.id));
      this.carregarTudo();
    } catch {
      this.acaoErro.set('Não foi possível remover o medicamento.');
    } finally {
      this.medicamentoParaRemover.set(null);
    }
  }

  async confirmarDose(medicamentoId: string, horarioPrevisto: string, foto: File | null): Promise<void> {
    const turno = this.turnoAberto();
    if (!turno) {
      return;
    }
    this.acaoErro.set(null);
    try {
      await firstValueFrom(this.doseService.registrar(medicamentoId, turno.id, horarioPrevisto, 'OK', foto));
      this.carregarTudo();
    } catch {
      this.acaoErro.set('Não foi possível confirmar a dose.');
    }
  }

  onFotoDoseSelecionada(medicamentoId: string, horarioPrevisto: string, event: Event): void {
    const input = event.target as HTMLInputElement;
    const foto = input.files?.[0] ?? null;
    if (foto) {
      this.confirmarDose(medicamentoId, horarioPrevisto, foto);
    }
  }

  async registrarOcorrencia(): Promise<void> {
    // Com turno aberto a ocorrência fica ligada a ele; sem turno, o Responsável registra direto.
    const turno = this.turnoAberto();
    if (this.formOcorrencia.invalid) {
      return;
    }
    const valores = this.formOcorrencia.getRawValue();
    this.acaoErro.set(null);
    try {
      await firstValueFrom(
        this.ocorrenciaService.registrar(this.pacienteId, turno?.id ?? null, valores.tipo, valores.descricao, valores.gravidade, null),
      );
      this.formOcorrencia.reset({ tipo: 'OUTRO', gravidade: 'BAIXA', descricao: '' });
      this.mostrarFormOcorrencia.set(false);
      this.carregarTudo();
    } catch {
      this.acaoErro.set('Não foi possível registrar a ocorrência.');
    }
  }

  async vincularCuidador(): Promise<void> {
    if (this.formVinculo.invalid) {
      return;
    }
    this.acaoErro.set(null);
    try {
      await firstValueFrom(this.cuidadorService.vincular(this.pacienteId, this.formVinculo.getRawValue().cuidadorId));
      this.formVinculo.reset();
      this.mostrarFormVinculo.set(false);
      this.carregarTudo();
    } catch {
      this.acaoErro.set('Não foi possível vincular este cuidador (talvez já esteja vinculado).');
    }
  }

  async confirmarDesvinculo(): Promise<void> {
    const v = this.cuidadorParaDesvincular();
    if (!v) return;
    this.acaoErro.set(null);
    try {
      await firstValueFrom(this.cuidadorService.desvincular(this.pacienteId, v.cuidadorId));
      this.carregarTudo();
    } catch {
      this.acaoErro.set('Não foi possível desvincular este cuidador.');
    } finally {
      this.cuidadorParaDesvincular.set(null);
    }
  }

  async confirmarExclusaoPaciente(): Promise<void> {
    this.acaoErro.set(null);
    try {
      await firstValueFrom(this.pacienteService.inativar(this.pacienteId));
      this.router.navigateByUrl('/responsavel/pacientes');
    } catch {
      this.acaoErro.set('Não foi possível remover este paciente.');
      this.confirmandoExclusaoPaciente.set(false);
    }
  }

  protected ehResponsavelAtual(usuarioId: string): boolean {
    return this.authService.usuarioAtual()?.id === usuarioId;
  }

  protected get usuarioAtual() {
    return this.authService.usuarioAtual();
  }
}
