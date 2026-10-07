import { Component, OnDestroy, OnInit, signal } from '@angular/core';

interface Anuncio {
  farmacia: string;
  oferta: string;
  selo: string;
  gradiente: string;
}

const ANUNCIOS: Anuncio[] = [
  {
    farmacia: 'Farmácia São Paulo',
    oferta: 'Até 20% de desconto em medicamentos de uso contínuo',
    selo: 'Parceiro StepCare',
    gradiente: 'linear-gradient(120deg, #3b5bdb 0%, #2f4bc0 100%)',
  },
  {
    farmacia: 'Droga Popular',
    oferta: 'Entrega em até 40 minutos para famílias cadastradas',
    selo: 'Frete grátis',
    gradiente: 'linear-gradient(120deg, #1fa17a 0%, #0d7a5c 100%)',
  },
  {
    farmacia: 'FarmaVida',
    oferta: 'Cupom exclusivo StepCare10 para novos pedidos',
    selo: 'Oferta limitada',
    gradiente: 'linear-gradient(120deg, #e08a2c 0%, #c4691a 100%)',
  },
];

const INTERVALO_MS = 5000;

@Component({
  selector: 'app-ad-banner',
  standalone: true,
  templateUrl: './ad-banner.component.html',
  styleUrl: './ad-banner.component.scss',
})
export class AdBannerComponent implements OnInit, OnDestroy {
  protected readonly anuncios = ANUNCIOS;
  protected readonly indiceAtual = signal(0);

  private timer?: ReturnType<typeof setInterval>;
  private toqueInicioX = 0;

  ngOnInit(): void {
    this.iniciarAutoAvanco();
  }

  ngOnDestroy(): void {
    this.pararAutoAvanco();
  }

  protected irPara(indice: number): void {
    this.indiceAtual.set(indice);
    this.reiniciarAutoAvanco();
  }

  protected anterior(): void {
    this.indiceAtual.update((i) => (i - 1 + this.anuncios.length) % this.anuncios.length);
    this.reiniciarAutoAvanco();
  }

  protected proximo(): void {
    this.indiceAtual.update((i) => (i + 1) % this.anuncios.length);
    this.reiniciarAutoAvanco();
  }

  protected aoTocarInicio(evento: TouchEvent): void {
    this.toqueInicioX = evento.touches[0]?.clientX ?? 0;
  }

  protected aoTocarFim(evento: TouchEvent): void {
    const fimX = evento.changedTouches[0]?.clientX ?? 0;
    const delta = fimX - this.toqueInicioX;
    if (Math.abs(delta) < 40) return;
    delta > 0 ? this.anterior() : this.proximo();
  }

  private iniciarAutoAvanco(): void {
    this.timer = setInterval(() => {
      this.indiceAtual.update((i) => (i + 1) % this.anuncios.length);
    }, INTERVALO_MS);
  }

  private pararAutoAvanco(): void {
    if (this.timer) {
      clearInterval(this.timer);
    }
  }

  private reiniciarAutoAvanco(): void {
    this.pararAutoAvanco();
    this.iniciarAutoAvanco();
  }
}
