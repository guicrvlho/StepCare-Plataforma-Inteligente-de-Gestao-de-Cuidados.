import { Component, OnInit, inject, input, signal } from '@angular/core';
import { RelatorioService, ResumoDia } from '../../core/services/relatorio.service';

const ICONE: Record<string, string> = {
  MEDICACAO: '💊',
  OCORRENCIA: '⚠',
  SINAL: '♥',
  TURNO: '👤',
  CHECKIN: '✓',
};

/** Resumo do dia em frases curtas, cada uma ligada ao registro de origem. */
@Component({
  selector: 'app-resumo-dia',
  standalone: true,
  template: `
    <section class="resumo">
      <div class="cab">
        <h2>Resumo de hoje</h2>
        <span class="sub">Gerado a partir dos registros · enviado às 20h</span>
      </div>
      @if (resumo(); as r) {
        <ul>
          @for (f of r.frases; track $index) {
            <li [title]="f.referencia ? 'Fonte: ' + f.referencia : 'Resumo agregado'">
              <span class="ico">{{ icone(f.categoria) }}</span>
              <span>{{ f.texto }}</span>
            </li>
          }
        </ul>
      } @else {
        <p class="vazio">Carregando…</p>
      }
    </section>
  `,
  styles: `
    :host { display: block; }
    .resumo { background: var(--surface-alt); border: 1px solid var(--border); border-radius: var(--radius-md);
      padding: 22px; display: flex; flex-direction: column; gap: 12px; }
    .cab { display: flex; flex-direction: column; gap: 2px; }
    h2 { margin: 0; font-family: var(--font-display); font-size: 16px; font-weight: 600; color: var(--ink); }
    .sub { font-size: 12px; color: var(--ink-muted); }
    ul { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 6px; }
    li { display: flex; gap: 10px; align-items: flex-start; font-size: 13px; color: var(--ink); line-height: 1.45;
      background: var(--surface); border: 1px solid var(--border); border-radius: 10px; padding: 8px 12px; }
    .ico { width: 18px; flex-shrink: 0; text-align: center; }
    .vazio { margin: 0; font-size: 13px; color: var(--ink-muted); }
  `,
})
export class ResumoDiaComponent implements OnInit {
  private readonly relatorioService = inject(RelatorioService);

  readonly pacienteId = input.required<string>();
  readonly resumo = signal<ResumoDia | null>(null);

  ngOnInit(): void {
    this.relatorioService.resumoDia(this.pacienteId()).subscribe({ next: (r) => this.resumo.set(r), error: () => {} });
  }

  icone(categoria: string): string {
    return ICONE[categoria] ?? '•';
  }
}
