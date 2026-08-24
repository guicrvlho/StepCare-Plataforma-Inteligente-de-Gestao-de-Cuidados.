import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { NotificacaoService } from '../../core/services/notificacao.service';
import { Notificacao } from '../../core/models/notificacao.model';

const INTERVALO_POLLING_MS = 10000;

@Component({
  selector: 'app-feed',
  standalone: true,
  templateUrl: './feed.component.html',
  styleUrl: './feed.component.scss',
})
export class FeedComponent implements OnInit, OnDestroy {
  private readonly notificacaoService = inject(NotificacaoService);
  private intervalo?: ReturnType<typeof setInterval>;

  readonly notificacoes = signal<Notificacao[]>([]);
  readonly carregando = signal(true);
  readonly erro = signal<string | null>(null);

  ngOnInit(): void {
    this.carregar();
    this.intervalo = setInterval(() => this.carregar(), INTERVALO_POLLING_MS);
  }

  ngOnDestroy(): void {
    if (this.intervalo) {
      clearInterval(this.intervalo);
    }
  }

  private carregar(): void {
    this.notificacaoService.listar().subscribe({
      next: (notificacoes) => {
        this.notificacoes.set(notificacoes);
        this.carregando.set(false);
      },
      error: () => {
        this.erro.set('Não foi possível carregar o feed.');
        this.carregando.set(false);
      },
    });
  }

  async marcarComoLida(id: string): Promise<void> {
    try {
      await firstValueFrom(this.notificacaoService.marcarComoLida(id));
      this.notificacoes.update((lista) => lista.map((n) => (n.id === id ? { ...n, lida: true } : n)));
    } catch {
      // silencioso: o próximo polling corrige o estado se algo falhar aqui
    }
  }
}
