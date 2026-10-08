import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { RelatorioService, Relatorio } from '../../core/services/relatorio.service';

/** Relatório do período para imprimir ou salvar em PDF (levar ao médico). */
@Component({
  selector: 'app-relatorio',
  standalone: true,
  imports: [DatePipe, DecimalPipe, RouterLink],
  templateUrl: './relatorio.component.html',
  styleUrl: './relatorio.component.scss',
})
export class RelatorioComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly relatorioService = inject(RelatorioService);

  readonly pacienteId = this.route.snapshot.paramMap.get('id') ?? '';
  readonly dias = signal(7);
  readonly relatorio = signal<Relatorio | null>(null);
  readonly erro = signal<string | null>(null);
  readonly geradoEm = new Date();

  readonly totalHoras = computed(() => (this.relatorio()?.turnos ?? []).reduce((s, t) => s + t.horas, 0));

  ngOnInit(): void {
    this.carregar();
  }

  mudarPeriodo(dias: number): void {
    this.dias.set(dias);
    this.carregar();
  }

  adesaoPct(a: { esperadas: number; tomadas: number; atrasadas: number }): number | null {
    return a.esperadas === 0 ? null : Math.round(((a.tomadas + a.atrasadas) / a.esperadas) * 100);
  }

  imprimir(): void {
    window.print();
  }

  private carregar(): void {
    this.relatorio.set(null);
    this.relatorioService.relatorio(this.pacienteId, this.dias()).subscribe({
      next: (r) => this.relatorio.set(r),
      error: () => this.erro.set('Não foi possível gerar o relatório.'),
    });
  }
}
