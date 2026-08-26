import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { PacienteService } from '../../core/services/paciente.service';
import { MedicamentoService } from '../../core/services/medicamento.service';
import { DoseService } from '../../core/services/dose.service';
import { TurnoService } from '../../core/services/turno.service';
import { Paciente } from '../../core/models/paciente.model';
import { CategoriaMedicamento, Medicamento } from '../../core/models/medicamento.model';
import { DosePendente, DoseRegistro } from '../../core/models/dose.model';
import { Turno } from '../../core/models/turno.model';

type Filtro = 'todos' | 'hoje' | 'estoque-baixo' | 'suspensos';

interface CardMedicamento {
  medicamento: Medicamento;
  badge: { texto: string; cor: string };
  proximaDose: DosePendente | null;
  ultimaDoseHoje: DoseRegistro | null;
  progresso: number;
}

function horaCurta(iso: string): string {
  return new Date(iso).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });
}

const CATEGORIA_LABEL: Record<CategoriaMedicamento, string> = {
  CARDIOVASCULAR: 'Cardiovascular',
  DIABETES: 'Diabetes',
  DOR_E_SONO: 'Dor e sono',
  VITAMINAS: 'Vitaminas',
  CURATIVOS: 'Curativos',
  OUTRO: 'Outro',
};

const CATEGORIA_COR: Record<CategoriaMedicamento, string> = {
  CARDIOVASCULAR: 'blue',
  DIABETES: 'green',
  DOR_E_SONO: 'violet',
  VITAMINAS: 'amber',
  CURATIVOS: 'red',
  OUTRO: 'gray',
};

const CATEGORIA_ICONE: Record<CategoriaMedicamento, string> = {
  CARDIOVASCULAR: 'M6 3h12M8 3v4l-3 9a4 4 0 0 0 4 5h6a4 4 0 0 0 4-5l-3-9V3',
  DIABETES: 'M12 3v18M5 8l7 4 7-4',
  DOR_E_SONO: 'M12 8v4l3 2',
  VITAMINAS: 'M12 4c3 4 5 6 5 9a5 5 0 0 1-10 0c0-3 2-5 5-9z',
  CURATIVOS: 'M14 4l6 6-9 9H5v-6zM9 9l6 6',
  OUTRO: 'M20.59 13.41 11 3.83A2 2 0 0 0 9.59 3H4a1 1 0 0 0-1 1v5.59a2 2 0 0 0 .59 1.41l9.58 9.58a2 2 0 0 0 2.82 0l4.6-4.6a2 2 0 0 0 0-2.82ZM7.5 7.5h.01',
};

function calcularProgresso(medicamento: Medicamento): number {
  const { quantidadeAtual, quantidadeInicial } = medicamento.estoque;
  if (!quantidadeInicial || quantidadeInicial <= 0) {
    return 0;
  }
  return Math.max(0, Math.min(100, Math.round((quantidadeAtual / quantidadeInicial) * 100)));
}

@Component({
  selector: 'app-medicamentos',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './medicamentos.component.html',
  styleUrl: './medicamentos.component.scss',
})
export class MedicamentosComponent implements OnInit {
  private readonly pacienteService = inject(PacienteService);
  private readonly medicamentoService = inject(MedicamentoService);
  private readonly doseService = inject(DoseService);
  private readonly turnoService = inject(TurnoService);
  private readonly fb = inject(FormBuilder);

  protected readonly paciente = signal<Paciente | null>(null);
  protected readonly medicamentos = signal<Medicamento[]>([]);
  protected readonly dosesPendentes = signal<DosePendente[]>([]);
  protected readonly dosesHojeTurno = signal<DoseRegistro[]>([]);
  protected readonly turnoAberto = signal<Turno | null>(null);

  protected readonly carregando = signal(true);
  protected readonly erro = signal<string | null>(null);
  protected readonly mostrarFormNovo = signal(false);

  protected readonly busca = signal('');
  protected readonly filtro = signal<Filtro>('todos');
  protected readonly categoriaSelecionada = signal<CategoriaMedicamento | null>(null);

  protected readonly categoriaLabel = CATEGORIA_LABEL;
  protected readonly categoriaCor = CATEGORIA_COR;
  protected readonly categoriaIcone = CATEGORIA_ICONE;
  protected readonly categorias = Object.keys(CATEGORIA_LABEL) as CategoriaMedicamento[];

  protected readonly estoqueEditandoId = signal<string | null>(null);
  protected readonly acaoErro = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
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

  readonly formEstoque = this.fb.nonNullable.group({
    quantidadeAtual: [0, [Validators.required, Validators.min(0)]],
  });

  private readonly dosesPorMedicamento = computed(() => {
    const mapa = new Map<string, DosePendente>();
    for (const d of [...this.dosesPendentes()].sort((a, b) => a.horarioPrevisto.localeCompare(b.horarioPrevisto))) {
      if (!mapa.has(d.medicamentoId)) {
        mapa.set(d.medicamentoId, d);
      }
    }
    return mapa;
  });

  private readonly ultimaDoseHojePorMedicamento = computed(() => {
    const mapa = new Map<string, DoseRegistro>();
    for (const d of [...this.dosesHojeTurno()].sort((a, b) => b.horarioPrevisto.localeCompare(a.horarioPrevisto))) {
      if (!mapa.has(d.medicamentoId)) {
        mapa.set(d.medicamentoId, d);
      }
    }
    return mapa;
  });

  protected readonly cards = computed<CardMedicamento[]>(() => {
    const pendentes = this.dosesPorMedicamento();
    const dadas = this.ultimaDoseHojePorMedicamento();

    return this.medicamentos().map((m) => {
      const proximaDose = pendentes.get(m.id) ?? null;
      const ultimaDoseHoje = dadas.get(m.id) ?? null;

      let badge: { texto: string; cor: string };
      if (!m.ativo) {
        badge = { texto: 'SUSPENSO', cor: 'gray' };
      } else if (m.estoque.estoqueBaixo) {
        badge = { texto: 'ESTOQUE BAIXO', cor: 'red' };
      } else if (proximaDose) {
        badge = proximaDose.atrasada
          ? { texto: 'ATRASADA', cor: 'red' }
          : { texto: `ÀS ${horaCurta(proximaDose.horarioPrevisto)}`, cor: 'amber' };
      } else if (ultimaDoseHoje) {
        badge = { texto: `DADO ${horaCurta(ultimaDoseHoje.horarioAplicado ?? ultimaDoseHoje.horarioPrevisto)}`, cor: 'green' };
      } else {
        badge = { texto: 'SEM DOSE HOJE', cor: 'blue' };
      }

      return { medicamento: m, badge, proximaDose, ultimaDoseHoje, progresso: calcularProgresso(m) };
    });
  });

  protected readonly categoriaCards = computed(() => {
    const medicamentos = this.medicamentos().filter((m) => m.ativo);
    return this.categorias
      .map((categoria) => ({
        categoria,
        label: this.categoriaLabel[categoria],
        cor: this.categoriaCor[categoria],
        icone: this.categoriaIcone[categoria],
        total: medicamentos.filter((m) => m.categoria === categoria).length,
      }))
      .filter((c) => c.total > 0);
  });

  protected readonly cardsFiltrados = computed(() => {
    const termo = this.busca().trim().toLowerCase();
    const filtro = this.filtro();
    const categoria = this.categoriaSelecionada();
    return this.cards()
      .filter((c) => !termo || c.medicamento.nome.toLowerCase().includes(termo))
      .filter((c) => !categoria || c.medicamento.categoria === categoria)
      .filter((c) => {
        if (filtro === 'hoje') {
          return c.proximaDose !== null;
        }
        if (filtro === 'estoque-baixo') {
          return c.medicamento.estoque.estoqueBaixo;
        }
        if (filtro === 'suspensos') {
          return !c.medicamento.ativo;
        }
        return true;
      });
  });

  protected alternarCategoria(categoria: CategoriaMedicamento): void {
    this.categoriaSelecionada.set(this.categoriaSelecionada() === categoria ? null : categoria);
  }

  protected readonly estoqueBaixoLista = computed(() =>
    this.medicamentos().filter((m) => m.ativo && m.estoque.estoqueBaixo),
  );

  protected readonly proximaDoseGeral = computed(() => {
    const lista = [...this.dosesPendentes()].sort((a, b) => a.horarioPrevisto.localeCompare(b.horarioPrevisto));
    return lista[0] ?? null;
  });

  protected readonly timelineHoje = computed(() => {
    type ItemTimeline = { hora: string; titulo: string; detalhe: string; status: 'ok' | 'atrasada' | 'idle'; label: string; ordenacao: string };
    const itens: ItemTimeline[] = [];

    for (const d of this.dosesHojeTurno()) {
      itens.push({
        hora: horaCurta(d.horarioAplicado ?? d.horarioPrevisto),
        titulo: d.medicamentoNome,
        detalhe: `Confirmado por ${d.confirmadoPorNome}`,
        status: 'ok',
        label: 'Dado',
        ordenacao: d.horarioPrevisto,
      });
    }
    for (const d of this.dosesPendentes()) {
      itens.push({
        hora: horaCurta(d.horarioPrevisto),
        titulo: d.medicamentoNome,
        detalhe: d.exigeFoto ? 'Requer foto na aplicação' : 'Confirmação simples',
        status: d.atrasada ? 'atrasada' : 'idle',
        label: d.atrasada ? 'Atrasada' : 'Prevista',
        ordenacao: d.horarioPrevisto,
      });
    }

    return itens.sort((a, b) => a.ordenacao.localeCompare(b.ordenacao));
  });

  ngOnInit(): void {
    this.carregar();
  }

  private carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    this.pacienteService.listar().subscribe({
      next: async (pacientes) => {
        const paciente = pacientes[0] ?? null;
        this.paciente.set(paciente);
        if (paciente) {
          await this.carregarDadosDoPaciente(paciente.id);
        }
        this.carregando.set(false);
      },
      error: () => {
        this.erro.set('Não foi possível carregar as medicações.');
        this.carregando.set(false);
      },
    });
  }

  private async carregarDadosDoPaciente(pacienteId: string): Promise<void> {
    const [medicamentos, dosesPendentes, turnos] = await Promise.all([
      firstValueFrom(this.medicamentoService.listarPorPaciente(pacienteId)),
      firstValueFrom(this.doseService.listarPendentesHoje(pacienteId)),
      firstValueFrom(this.turnoService.listarPorPaciente(pacienteId, 'ABERTO')),
    ]);
    this.medicamentos.set(medicamentos);
    this.dosesPendentes.set(dosesPendentes);
    const turnoAberto = turnos[0] ?? null;
    this.turnoAberto.set(turnoAberto);

    if (turnoAberto) {
      const doses = await firstValueFrom(this.doseService.listarPorTurno(turnoAberto.id)).catch(() => []);
      this.dosesHojeTurno.set(doses.filter((d) => d.status === 'OK'));
    } else {
      this.dosesHojeTurno.set([]);
    }
  }

  private recarregarSilenciosamente(): void {
    const paciente = this.paciente();
    if (paciente) {
      this.carregarDadosDoPaciente(paciente.id);
    }
  }

  async salvarMedicamento(): Promise<void> {
    const paciente = this.paciente();
    if (this.form.invalid || !paciente) {
      return;
    }
    const valores = this.form.getRawValue();
    const horarios = valores.horarios
      .split(',')
      .map((h) => h.trim())
      .filter((h) => h.length > 0)
      .map((h) => (h.length === 5 ? `${h}:00` : h));

    this.erro.set(null);
    try {
      await firstValueFrom(
        this.medicamentoService.criar(paciente.id, {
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
      this.form.reset({ exigeFoto: false, categoria: 'OUTRO', quantidadeInicial: 0, quantidadeMinimaAlerta: 0, unidade: 'comprimido' });
      this.mostrarFormNovo.set(false);
      this.recarregarSilenciosamente();
    } catch {
      this.erro.set('Não foi possível cadastrar o medicamento. Confira os horários (ex.: 08:00, 20:00).');
    }
  }

  iniciarReporEstoque(m: Medicamento): void {
    this.estoqueEditandoId.set(m.id);
    this.formEstoque.setValue({ quantidadeAtual: m.estoque.quantidadeAtual });
  }

  async salvarEstoque(m: Medicamento): Promise<void> {
    if (this.formEstoque.invalid) {
      return;
    }
    this.acaoErro.set(null);
    try {
      await firstValueFrom(
        this.medicamentoService.atualizarEstoque(
          m.id,
          Number(this.formEstoque.getRawValue().quantidadeAtual),
          m.estoque.quantidadeMinimaAlerta,
        ),
      );
      this.estoqueEditandoId.set(null);
      this.recarregarSilenciosamente();
    } catch {
      this.acaoErro.set('Não foi possível atualizar o estoque.');
    }
  }

  protected readonly horaCurta = horaCurta;

  async confirmarDose(medicamentoId: string, horarioPrevisto: string, foto: File | null): Promise<void> {
    const turno = this.turnoAberto();
    if (!turno) {
      return;
    }
    this.acaoErro.set(null);
    try {
      await firstValueFrom(this.doseService.registrar(medicamentoId, turno.id, horarioPrevisto, 'OK', foto));
      this.recarregarSilenciosamente();
    } catch {
      this.acaoErro.set('Não foi possível confirmar a dose.');
    }
  }

  async remover(m: Medicamento): Promise<void> {
    this.acaoErro.set(null);
    try {
      await firstValueFrom(this.medicamentoService.inativar(m.id));
      this.recarregarSilenciosamente();
    } catch {
      this.acaoErro.set('Não foi possível remover o medicamento.');
    }
  }

  onFotoSelecionada(medicamentoId: string, horarioPrevisto: string, event: Event): void {
    const input = event.target as HTMLInputElement;
    const foto = input.files?.[0] ?? null;
    if (foto) {
      this.confirmarDose(medicamentoId, horarioPrevisto, foto);
    }
  }
}
