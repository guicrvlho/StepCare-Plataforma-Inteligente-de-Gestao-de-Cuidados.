import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { PacienteService } from '../../core/services/paciente.service';
import { TurnoService } from '../../core/services/turno.service';
import { DoseService } from '../../core/services/dose.service';
import { OcorrenciaService } from '../../core/services/ocorrencia.service';
import { MedicamentoService } from '../../core/services/medicamento.service';
import { Paciente } from '../../core/models/paciente.model';
import { Turno } from '../../core/models/turno.model';
import { DosePendente } from '../../core/models/dose.model';
import { GravidadeOcorrencia, Ocorrencia, TipoOcorrencia } from '../../core/models/ocorrencia.model';
import { Medicamento } from '../../core/models/medicamento.model';

const TIPO_OCORRENCIA_LABEL: Record<TipoOcorrencia, string> = {
  CRISE: 'Crise',
  RECUSA_ALIMENTO: 'Recusa de alimento',
  FEBRE: 'Febre',
  HUMOR: 'Mudança de humor',
  QUEDA: 'Queda',
  OUTRO: 'Outro',
};

const GRAVIDADE_COR: Record<GravidadeOcorrencia, string> = {
  ALTA: '#e8546a',
  MEDIA: '#e8a33c',
  BAIXA: '#7f9fe8',
};

const DIA_SEMANA_LABEL = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb'];

function calcularIdade(dataNascimentoIso: string): number {
  const nascimento = new Date(dataNascimentoIso);
  const hoje = new Date();
  let idade = hoje.getFullYear() - nascimento.getFullYear();
  const aindaNaoFezAniversario =
    hoje.getMonth() < nascimento.getMonth() ||
    (hoje.getMonth() === nascimento.getMonth() && hoje.getDate() < nascimento.getDate());
  if (aindaNaoFezAniversario) {
    idade--;
  }
  return idade;
}

function formatarDataHora(iso: string): string {
  const data = new Date(iso);
  const hora = data.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });
  const hoje = new Date();
  if (data.toDateString() === hoje.toDateString()) {
    return `Hoje, ${hora}`;
  }
  const ontem = new Date(hoje);
  ontem.setDate(hoje.getDate() - 1);
  if (data.toDateString() === ontem.toDateString()) {
    return `Ontem, ${hora}`;
  }
  return `${data.toLocaleDateString('pt-BR', { day: '2-digit', month: 'short' })}, ${hora}`;
}

function mesmoDia(a: Date, b: Date): boolean {
  return a.toDateString() === b.toDateString();
}

@Component({
  selector: 'app-inicio',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './inicio.component.html',
  styleUrl: './inicio.component.scss',
})
export class InicioComponent implements OnInit {
  protected readonly authService = inject(AuthService);
  private readonly pacienteService = inject(PacienteService);
  private readonly turnoService = inject(TurnoService);
  private readonly doseService = inject(DoseService);
  private readonly ocorrenciaService = inject(OcorrenciaService);
  private readonly medicamentoService = inject(MedicamentoService);
  private readonly router = inject(Router);

  protected readonly carregando = signal(true);
  protected readonly erro = signal<string | null>(null);

  protected readonly paciente = signal<Paciente | null>(null);
  protected readonly turnoAberto = signal<Turno | null>(null);
  protected readonly dosesPendentes = signal<DosePendente[]>([]);
  protected readonly ocorrencias = signal<Ocorrencia[]>([]);
  protected readonly medicamentos = signal<Medicamento[]>([]);

  protected readonly primeiroNome = computed(() => {
    const nome = this.authService.usuarioAtual()?.nome ?? 'Responsável';
    return nome.split(' ')[0];
  });

  protected readonly idadePaciente = computed(() => {
    const paciente = this.paciente();
    return paciente ? calcularIdade(paciente.dataNascimento) : null;
  });

  protected readonly ocorrenciasDaSemana = computed(() => {
    const ocorrencias = this.ocorrencias();
    const hoje = new Date();
    const dias = Array.from({ length: 7 }, (_, indice) => {
      const data = new Date(hoje);
      data.setDate(hoje.getDate() - (6 - indice));
      const quantidade = ocorrencias.filter((o) => mesmoDia(new Date(o.criadoEm), data)).length;
      return { label: DIA_SEMANA_LABEL[data.getDay()], quantidade };
    });
    const maximo = Math.max(1, ...dias.map((d) => d.quantidade));
    return dias.map((d) => ({ ...d, altura: d.quantidade === 0 ? 6 : Math.round((d.quantidade / maximo) * 100) }));
  });

  protected readonly ocorrenciasRecentes = computed(() =>
    [...this.ocorrencias()]
      .sort((a, b) => new Date(b.criadoEm).getTime() - new Date(a.criadoEm).getTime())
      .slice(0, 3)
      .map((o) => ({
        cor: GRAVIDADE_COR[o.gravidade],
        texto: o.descricao?.trim() || TIPO_OCORRENCIA_LABEL[o.tipo],
        quando: formatarDataHora(o.criadoEm),
      })),
  );

  protected readonly medicacoesHoje = computed(() =>
    [...this.dosesPendentes()]
      .sort((a, b) => a.horarioPrevisto.localeCompare(b.horarioPrevisto))
      .map((d) => ({
        hora: new Date(d.horarioPrevisto).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' }),
        nome: d.medicamentoNome,
        detalhe: d.exigeFoto ? 'Requer foto na aplicação' : 'Confirmação simples',
        status: d.atrasada ? 'atrasada' : 'idle',
        label: d.atrasada ? 'Atrasada' : 'Prevista',
      })),
  );

  protected readonly medicamentosAtivos = computed(() => this.medicamentos().filter((m) => m.ativo));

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

  protected readonly cuidadorIniciais = computed(() => {
    const nome = this.turnoResumo()?.cuidadorNome ?? '';
    return nome
      .split(' ')
      .filter(Boolean)
      .slice(0, 2)
      .map((parte) => parte[0]?.toUpperCase())
      .join('');
  });

  ngOnInit(): void {
    this.carregar();
  }

  private async carregar(): Promise<void> {
    this.carregando.set(true);
    this.erro.set(null);
    try {
      const pacientes = await firstValueFrom(this.pacienteService.listar());
      const paciente = pacientes[0] ?? null;
      this.paciente.set(paciente);

      if (paciente) {
        const [turnos, dosesPendentes, ocorrencias, medicamentos] = await Promise.all([
          firstValueFrom(this.turnoService.listarPorPaciente(paciente.id, 'ABERTO')),
          firstValueFrom(this.doseService.listarPendentesHoje(paciente.id)),
          firstValueFrom(this.ocorrenciaService.listarPorPaciente(paciente.id)),
          firstValueFrom(this.medicamentoService.listarPorPaciente(paciente.id)),
        ]);
        this.turnoAberto.set(turnos[0] ?? null);
        this.dosesPendentes.set(dosesPendentes);
        this.ocorrencias.set(ocorrencias);
        this.medicamentos.set(medicamentos);
      }
    } catch {
      this.erro.set('Não foi possível carregar os dados do painel.');
    } finally {
      this.carregando.set(false);
    }
  }

  sair(): void {
    this.authService.sair();
    this.router.navigateByUrl('/entrar');
  }
}
