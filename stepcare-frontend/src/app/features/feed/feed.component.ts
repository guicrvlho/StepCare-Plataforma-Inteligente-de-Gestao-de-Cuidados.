import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { NotificacaoService } from '../../core/services/notificacao.service';
import { EnvioWhatsapp, Notificacao, TipoNotificacao } from '../../core/models/notificacao.model';
import { AuthService } from '../../core/auth/auth.service';

const INTERVALO_POLLING_MS = 10000;

type Filtro = 'all' | 'ALTA' | 'MEDIA' | 'MEDICACAO' | 'TURNO';
type Categoria = 'OCORRENCIA' | 'MEDICACAO' | 'TURNO';
type Gravidade = 'ALTA' | 'MEDIA' | 'ROUTINE';

interface FeedCard {
  id: string;
  lida: boolean;
  titulo: string;
  corpo: string | null;
  tipo: TipoNotificacao;
  categoria: Categoria;
  gravidade: Gravidade;
  hora: string;
  quando: string;
  icone: string;
  accentBar: string;
  iconeWrap: string;
  badgeChip: string;
  badgeTexto: string;
  whatsapp: string | null;
}

interface FatiaDonut {
  pct: number;
  dash: string;
  offset: number;
}

@Component({
  selector: 'app-feed',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './feed.component.html',
  styleUrl: './feed.component.scss',
})
export class FeedComponent implements OnInit, OnDestroy {
  private readonly notificacaoService = inject(NotificacaoService);
  private intervalo?: ReturnType<typeof setInterval>;

  readonly notificacoes = signal<Notificacao[]>([]);
  readonly carregando = signal(true);
  readonly erro = signal<string | null>(null);

  readonly filtro = signal<Filtro>('all');
  readonly busca = signal('');

  /** Canal WhatsApp: telefone do responsável e últimas mensagens enviadas (simuladas até haver API da Meta). */
  private readonly authService = inject(AuthService);
  readonly envios = signal<EnvioWhatsapp[]>([]);
  readonly telefone = computed(() => this.authService.usuarioAtual()?.telefone ?? null);
  readonly telefoneEdicao = signal('');
  readonly erroTelefone = signal<string | null>(null);

  async salvarTelefone(): Promise<void> {
    this.erroTelefone.set(null);
    try {
      await this.authService.atualizarTelefone(this.telefoneEdicao());
      this.telefoneEdicao.set('');
    } catch (e) {
      const mensagem = (e as { error?: { message?: string } }).error?.message;
      this.erroTelefone.set(mensagem ?? 'Não foi possível salvar o telefone.');
    }
  }

  protected horaCurta(iso: string): string {
    return new Date(iso).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });
  }

  readonly cards = computed<FeedCard[]>(() =>
    this.notificacoes().map((n) => this.montarCard(n)),
  );

  readonly cardsFiltrados = computed<FeedCard[]>(() => {
    const filtro = this.filtro();
    const termo = this.busca().trim().toLowerCase();
    return this.cards().filter((c) => {
      const texto = `${c.titulo} ${c.corpo ?? ''}`.toLowerCase();
      const okBusca = termo === '' || texto.includes(termo);
      const okFiltro =
        filtro === 'all' ||
        (filtro === 'ALTA' && c.gravidade === 'ALTA') ||
        (filtro === 'MEDIA' && c.gravidade === 'MEDIA') ||
        (filtro === 'MEDICACAO' && c.categoria === 'MEDICACAO') ||
        (filtro === 'TURNO' && c.categoria === 'TURNO');
      return okBusca && okFiltro;
    });
  });

  readonly totalHoje = computed(() => {
    const hoje = new Date().toDateString();
    return this.cards().filter((c) => new Date(this.notificacaoPorId(c.id)!.criadoEm).toDateString() === hoje).length;
  });
  readonly naoLidas = computed(() => this.cards().filter((c) => !c.lida).length);
  readonly gravidadeAlta = computed(() => this.cards().filter((c) => c.gravidade === 'ALTA').length);
  readonly dosesAtrasadas = computed(() => this.cards().filter((c) => c.tipo === 'DOSE_ATRASADA').length);

  readonly alertasAbertos = computed(() =>
    this.cards().filter((c) => !c.lida && (c.gravidade === 'ALTA' || c.tipo === 'DOSE_ATRASADA')),
  );

  readonly dataHoje = computed(() =>
    new Date().toLocaleDateString('pt-BR', { day: '2-digit', month: 'long' }),
  );

  /** Distribuição do donut: críticas (ALTA) + medicações + o restante como moderadas, somando o total. */
  readonly distribuicao = computed(() => {
    const cards = this.cards();
    if (cards.length === 0) {
      const vazia: FatiaDonut = { pct: 0, dash: '0 100', offset: 0 };
      return { total: 0, medicacoes: vazia, moderadas: vazia, criticas: vazia };
    }
    const total = cards.length;
    const criticas = cards.filter((c) => c.gravidade === 'ALTA').length;
    const medicacoes = cards.filter((c) => c.categoria === 'MEDICACAO').length;
    const moderadas = Math.max(cards.length - criticas - medicacoes, 0);

    const pMed = Math.round((medicacoes / total) * 100);
    const pMod = Math.round((moderadas / total) * 100);
    const pCri = Math.max(100 - pMed - pMod, 0);

    const fatia = (pct: number, offset: number): FatiaDonut => ({ pct, dash: `${pct} ${100 - pct}`, offset });
    return {
      total: cards.length,
      medicacoes: fatia(pMed, 0),
      moderadas: fatia(pMod, -pMed),
      criticas: fatia(pCri, -(pMed + pMod)),
    };
  });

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
    this.notificacaoService.listarEnvios().subscribe({ next: (envios) => this.envios.set(envios), error: () => {} });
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

  async marcarTodasComoLidas(): Promise<void> {
    const pendentes = this.notificacoes().filter((n) => !n.lida);
    await Promise.all(pendentes.map((n) => this.marcarComoLida(n.id)));
  }

  private notificacaoPorId(id: string): Notificacao | undefined {
    return this.notificacoes().find((n) => n.id === id);
  }

  private montarCard(n: Notificacao): FeedCard {
    const texto = `${n.titulo} ${n.corpo ?? ''}`.toLowerCase();
    const criado = new Date(n.criadoEm);

    let categoria: Categoria = 'OCORRENCIA';
    let gravidade: Gravidade = 'MEDIA';
    let icone = 'notifications';
    let accentBar = 'bg-status-warning';
    let iconeWrap = 'bg-amber-50 text-status-warning';
    let badgeChip = 'bg-amber-100 text-status-warning';
    let badgeTexto = 'Registro';

    switch (n.tipo) {
      case 'OCORRENCIA_REGISTRADA': {
        categoria = 'OCORRENCIA';
        const critica = /queda|convuls|inconsci|desmaio|grave|emerg/.test(texto);
        gravidade = critica ? 'ALTA' : 'MEDIA';
        icone = critica ? 'personal_injury' : 'monitor_heart';
        accentBar = critica ? 'bg-status-error' : 'bg-status-warning';
        iconeWrap = critica ? 'bg-error-container text-status-error' : 'bg-amber-50 text-status-warning';
        badgeChip = critica ? 'bg-error-container text-status-error' : 'bg-amber-100 text-status-warning';
        badgeTexto = critica ? 'Gravidade ALTA' : 'Gravidade MÉDIA';
        break;
      }
      case 'DOSE_REGISTRADA':
        categoria = 'MEDICACAO';
        gravidade = 'ROUTINE';
        icone = 'check_circle';
        accentBar = 'bg-status-success';
        iconeWrap = 'bg-emerald-50 text-status-success';
        badgeChip = 'bg-emerald-100 text-status-success';
        badgeTexto = 'Dose administrada';
        break;
      case 'DOSE_ATRASADA':
        categoria = 'MEDICACAO';
        gravidade = 'MEDIA';
        icone = 'alarm_on';
        accentBar = 'bg-status-warning';
        iconeWrap = 'bg-amber-50 text-status-warning';
        badgeChip = 'bg-amber-100 text-status-warning';
        badgeTexto = 'Dose atrasada';
        break;
      case 'ESTOQUE_BAIXO':
        categoria = 'MEDICACAO';
        gravidade = 'MEDIA';
        icone = 'inventory_2';
        accentBar = 'bg-status-warning';
        iconeWrap = 'bg-amber-50 text-status-warning';
        badgeChip = 'bg-amber-100 text-status-warning';
        badgeTexto = 'Estoque baixo';
        break;
      case 'TURNO_ABERTO':
        categoria = 'TURNO';
        gravidade = 'ROUTINE';
        icone = 'login';
        accentBar = 'bg-primary';
        iconeWrap = 'bg-primary-fixed text-primary';
        badgeChip = 'bg-secondary-fixed text-on-secondary-fixed-variant';
        badgeTexto = 'Turno aberto';
        break;
      case 'TURNO_FECHADO':
        categoria = 'TURNO';
        gravidade = 'ROUTINE';
        icone = 'badge';
        accentBar = 'bg-primary';
        iconeWrap = 'bg-primary-fixed text-primary';
        badgeChip = 'bg-secondary-fixed text-on-secondary-fixed-variant';
        badgeTexto = 'Turno fechado';
        break;
      case 'TURNO_NAO_INICIADO':
        categoria = 'TURNO';
        gravidade = 'ALTA';
        icone = 'person_alert';
        accentBar = 'bg-status-error';
        iconeWrap = 'bg-error-container text-status-error';
        badgeChip = 'bg-error-container text-status-error';
        badgeTexto = 'Plantão não iniciado';
        break;
      case 'SOS':
      case 'SAIDA_AREA_SEGURA':
      case 'CHECKIN_PERDIDO':
        categoria = 'OCORRENCIA';
        gravidade = 'ALTA';
        icone = n.tipo === 'SOS' ? 'sos' : n.tipo === 'SAIDA_AREA_SEGURA' ? 'wrong_location' : 'person_search';
        accentBar = 'bg-status-error';
        iconeWrap = 'bg-error-container text-status-error';
        badgeChip = 'bg-error-container text-status-error';
        badgeTexto = n.tipo === 'SOS' ? 'SOS' : n.tipo === 'SAIDA_AREA_SEGURA' ? 'Saiu da área segura' : 'Check-in sem resposta';
        break;
      case 'SINAL_VITAL_ALERTA':
        categoria = 'OCORRENCIA';
        gravidade = 'MEDIA';
        icone = 'monitor_heart';
        badgeTexto = 'Sinal vital fora da faixa';
        break;
      case 'RESUMO_DIA':
        categoria = 'TURNO';
        gravidade = 'ROUTINE';
        icone = 'summarize';
        accentBar = 'bg-primary';
        iconeWrap = 'bg-primary-fixed text-primary';
        badgeChip = 'bg-secondary-fixed text-on-secondary-fixed-variant';
        badgeTexto = 'Resumo do dia';
        break;
      case 'REPOSICAO_SOLICITADA':
        categoria = 'MEDICACAO';
        gravidade = 'ROUTINE';
        icone = 'local_pharmacy';
        accentBar = 'bg-primary';
        iconeWrap = 'bg-primary-fixed text-primary';
        badgeChip = 'bg-secondary-fixed text-on-secondary-fixed-variant';
        badgeTexto = 'Reposição solicitada';
        break;
    }

    return {
      id: n.id,
      lida: n.lida,
      titulo: n.titulo,
      corpo: n.corpo,
      tipo: n.tipo,
      categoria,
      gravidade,
      hora: criado.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' }),
      quando: criado.toLocaleDateString('pt-BR', { day: '2-digit', month: 'short' }),
      icone,
      accentBar,
      iconeWrap,
      badgeChip,
      badgeTexto,
      whatsapp: n.whatsapp,
    };
  }
}
