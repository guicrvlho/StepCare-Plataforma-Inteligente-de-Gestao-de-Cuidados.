import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { SinalVitalService } from '../../core/services/sinal-vital.service';
import { SinalVital, TIPOS_SINAL, TipoSinalVital } from '../../core/models/sinal-vital.model';

interface Ponto {
  x: number;
  y: number;
  y2: number | null;
  sinal: SinalVital;
}

const LARGURA = 300;
const ALTURA = 110;
const MARGEM = 10;

/** Últimos sinais vitais, registro de nova medição e gráfico de evolução (30 dias). */
@Component({
  selector: 'app-sinais-vitais',
  standalone: true,
  imports: [FormsModule, DatePipe],
  templateUrl: './sinais-vitais.component.html',
  styleUrl: './sinais-vitais.component.scss',
})
export class SinaisVitaisComponent implements OnInit {
  private readonly sinalService = inject(SinalVitalService);

  readonly pacienteId = input.required<string>();

  protected readonly tipos = TIPOS_SINAL;
  protected readonly largura = LARGURA;
  protected readonly altura = ALTURA;

  readonly sinais = signal<SinalVital[]>([]);
  readonly tipoGrafico = signal<TipoSinalVital>('PRESSAO_ARTERIAL');
  readonly mostrarForm = signal(false);
  readonly erro = signal<string | null>(null);

  readonly formTipo = signal<TipoSinalVital>('PRESSAO_ARTERIAL');
  readonly formValor = signal<number | null>(null);
  readonly formValor2 = signal<number | null>(null);
  readonly formObs = signal('');

  /** Última medição de cada tipo. */
  readonly ultimos = computed(() => {
    const mapa = new Map<TipoSinalVital, SinalVital>();
    for (const s of this.sinais()) {
      mapa.set(s.tipo, s);
    }
    return mapa;
  });

  readonly pontos = computed<Ponto[]>(() => {
    const serie = this.sinais().filter((s) => s.tipo === this.tipoGrafico());
    if (serie.length === 0) {
      return [];
    }
    const valores = serie.flatMap((s) => (s.valor2 != null ? [s.valor, s.valor2] : [s.valor]));
    const min = Math.min(...valores);
    const max = Math.max(...valores);
    const faixa = max - min || 1;
    const t0 = new Date(serie[0].medidoEm).getTime();
    const t1 = new Date(serie[serie.length - 1].medidoEm).getTime();
    const tempo = t1 - t0 || 1;
    const y = (v: number) => ALTURA - MARGEM - ((v - min) / faixa) * (ALTURA - 2 * MARGEM);
    return serie.map((s) => ({
      x: serie.length === 1 ? LARGURA / 2 : MARGEM + ((new Date(s.medidoEm).getTime() - t0) / tempo) * (LARGURA - 2 * MARGEM),
      y: y(s.valor),
      y2: s.valor2 != null ? y(s.valor2) : null,
      sinal: s,
    }));
  });

  readonly linha = computed(() => this.pontos().map((p) => `${p.x},${p.y}`).join(' '));
  readonly linha2 = computed(() =>
    this.pontos()
      .filter((p) => p.y2 != null)
      .map((p) => `${p.x},${p.y2}`)
      .join(' '),
  );

  ngOnInit(): void {
    this.carregar();
  }

  private carregar(): void {
    this.sinalService.listar(this.pacienteId()).subscribe({
      next: (sinais) => this.sinais.set(sinais),
      error: () => this.erro.set('Não foi possível carregar os sinais vitais.'),
    });
  }

  rotuloTipo(tipo: TipoSinalVital): string {
    return this.tipos.find((t) => t.tipo === tipo)?.rotulo ?? tipo;
  }

  abrirForm(tipo: TipoSinalVital): void {
    this.formTipo.set(tipo);
    this.formValor.set(null);
    this.formValor2.set(null);
    this.formObs.set('');
    this.erro.set(null);
    this.mostrarForm.set(true);
  }

  async salvar(): Promise<void> {
    const valor = this.formValor();
    if (valor == null || valor <= 0) {
      this.erro.set('Informe o valor medido.');
      return;
    }
    if (this.formTipo() === 'PRESSAO_ARTERIAL' && (this.formValor2() == null || this.formValor2()! <= 0)) {
      this.erro.set('Informe a pressão máxima e a mínima (ex.: 120 e 80).');
      return;
    }
    this.erro.set(null);
    try {
      const sinal = await firstValueFrom(
        this.sinalService.registrar(this.pacienteId(), {
          tipo: this.formTipo(),
          valor,
          valor2: this.formValor2(),
          observacao: this.formObs() || null,
        }),
      );
      this.sinais.update((lista) => [...lista, sinal]);
      this.tipoGrafico.set(sinal.tipo);
      this.mostrarForm.set(false);
    } catch (e) {
      const mensagem = (e as { error?: { message?: string } }).error?.message;
      this.erro.set(mensagem ?? 'Não foi possível registrar a medição.');
    }
  }
}
