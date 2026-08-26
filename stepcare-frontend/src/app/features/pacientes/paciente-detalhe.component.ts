import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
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
import { CategoriaMedicamento, Medicamento } from '../../core/models/medicamento.model';
import { CuidadorPaciente } from '../../core/models/cuidador-paciente.model';
import { Usuario } from '../../core/models/usuario.model';
import { Turno } from '../../core/models/turno.model';
import { DosePendente } from '../../core/models/dose.model';
import { GravidadeOcorrencia, Ocorrencia, TipoOcorrencia } from '../../core/models/ocorrencia.model';
import { calcularIdade, formatarDataHora, horaCurta } from '../../core/utils/data.util';
import { extrairTelefone } from '../../core/utils/telefone.util';
import { TIPO_OCORRENCIA_LABEL, GRAVIDADE_COR } from '../../core/utils/ocorrencia.util';

@Component({
  selector: 'app-paciente-detalhe',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './paciente-detalhe.component.html',
  styleUrl: './paciente-detalhe.component.scss',
})
export class PacienteDetalheComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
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

  readonly mostrarFormMedicamento = signal(false);
  readonly mostrarFormVinculo = signal(false);
  readonly mostrarFormOcorrencia = signal(false);
  readonly mostrarFormEditar = signal(false);

  readonly formMedicamento = this.fb.nonNullable.group({
    nome: ['', Validators.required],
    dosagem: ['', Validators.required],
    via: [''],
    categoria: ['OUTRO' as CategoriaMedicamento, Validators.required],
    horarios: ['', Validators.required],
    exigeFoto: [false],
    quantidadeInicial: [0, [Validators.required, Validators.min(0)]],
    quantidadeMinimaAlerta: [0, [Validators.required, Validators.min(0)]],
    unidade: ['comprimido', Validators.required],
  });

  readonly formVinculo = this.fb.nonNullable.group({
    cuidadorId: ['', Validators.required],
  });

  readonly formOcorrencia = this.fb.nonNullable.group({
    tipo: ['OUTRO' as TipoOcorrencia, Validators.required],
    gravidade: ['BAIXA' as GravidadeOcorrencia, Validators.required],
    descricao: [''],
  });

  readonly formEditar = this.fb.nonNullable.group({
    nome: ['', Validators.required],
    dataNascimento: ['', Validators.required],
    moduloAtivo: ['IDOSO' as Paciente['moduloAtivo'], Validators.required],
    contatoEmergencia: [''],
    alergias: [''],
    fobias: [''],
    medicoResponsavel: [''],
  });

  protected readonly idade = computed(() => {
    const paciente = this.paciente();
    return paciente ? calcularIdade(paciente.dataNascimento) : null;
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

  iniciarEdicao(): void {
    const paciente = this.paciente();
    if (!paciente) {
      return;
    }
    this.formEditar.setValue({
      nome: paciente.nome,
      dataNascimento: paciente.dataNascimento,
      moduloAtivo: paciente.moduloAtivo,
      contatoEmergencia: paciente.contatoEmergencia ?? '',
      alergias: paciente.alergias ?? '',
      fobias: paciente.fobias ?? '',
      medicoResponsavel: paciente.medicoResponsavel ?? '',
    });
    this.mostrarFormEditar.set(true);
  }

  async salvarEdicao(): Promise<void> {
    if (this.formEditar.invalid) {
      return;
    }
    this.acaoErro.set(null);
    try {
      await firstValueFrom(this.pacienteService.atualizar(this.pacienteId, this.formEditar.getRawValue()));
      this.mostrarFormEditar.set(false);
      this.carregarTudo();
    } catch {
      this.acaoErro.set('Não foi possível salvar as alterações da ficha.');
    }
  }

  async salvarMedicamento(): Promise<void> {
    if (this.formMedicamento.invalid) {
      return;
    }
    const valores = this.formMedicamento.getRawValue();
    const horarios = valores.horarios
      .split(',')
      .map((h) => h.trim())
      .filter((h) => h.length > 0)
      .map((h) => (h.length === 5 ? `${h}:00` : h));

    this.acaoErro.set(null);
    try {
      await firstValueFrom(
        this.medicamentoService.criar(this.pacienteId, {
          nome: valores.nome,
          dosagem: valores.dosagem,
          via: valores.via || null,
          categoria: valores.categoria,
          horarios,
          exigeFoto: valores.exigeFoto,
          quantidadeInicial: Number(valores.quantidadeInicial),
          quantidadeMinimaAlerta: Number(valores.quantidadeMinimaAlerta),
          unidade: valores.unidade,
        }),
      );
      this.formMedicamento.reset({
        exigeFoto: false,
        categoria: 'OUTRO',
        quantidadeInicial: 0,
        quantidadeMinimaAlerta: 0,
        unidade: 'comprimido',
      });
      this.mostrarFormMedicamento.set(false);
      this.carregarTudo();
    } catch {
      this.acaoErro.set('Não foi possível cadastrar o medicamento. Confira os horários (ex.: 08:00, 20:00).');
    }
  }

  async inativarMedicamento(id: string): Promise<void> {
    this.acaoErro.set(null);
    try {
      await firstValueFrom(this.medicamentoService.inativar(id));
      this.carregarTudo();
    } catch {
      this.acaoErro.set('Não foi possível remover o medicamento.');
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
    const turno = this.turnoAberto();
    if (this.formOcorrencia.invalid || !turno) {
      return;
    }
    const valores = this.formOcorrencia.getRawValue();
    this.acaoErro.set(null);
    try {
      await firstValueFrom(
        this.ocorrenciaService.registrar(this.pacienteId, turno.id, valores.tipo, valores.descricao, valores.gravidade, null),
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

  async desvincularCuidador(cuidadorId: string): Promise<void> {
    this.acaoErro.set(null);
    try {
      await firstValueFrom(this.cuidadorService.desvincular(this.pacienteId, cuidadorId));
      this.carregarTudo();
    } catch {
      this.acaoErro.set('Não foi possível desvincular este cuidador.');
    }
  }

  protected ehResponsavelAtual(usuarioId: string): boolean {
    return this.authService.usuarioAtual()?.id === usuarioId;
  }

  protected get usuarioAtual() {
    return this.authService.usuarioAtual();
  }
}
