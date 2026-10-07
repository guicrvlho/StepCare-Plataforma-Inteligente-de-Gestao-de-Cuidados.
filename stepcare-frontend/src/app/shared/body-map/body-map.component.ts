import {
  AfterViewInit,
  Component,
  ElementRef,
  Input,
  OnDestroy,
  ViewChild,
  inject,
  signal,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import * as THREE from 'three';
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js';
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js';
import { MarcacaoCorporal } from '../../core/models/marcacao-corporal.model';
import { MarcacaoCorporalService } from '../../core/services/marcacao-corporal.service';

interface BadgeSelecionado {
  id: string | null;
  titulo: string;
  x: number;
  y: number;
  novo: boolean;
}

/** Modelo 3D: "Cesium Man" (Analytical Graphics/Cesium), licença CC BY 4.0. */
const MODELO_URL = 'models/corpo.glb';
const COR_PIN = '#3b5bdb';

@Component({
  selector: 'app-body-map',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './body-map.component.html',
  styleUrl: './body-map.component.scss',
})
export class BodyMapComponent implements AfterViewInit, OnDestroy {
  @ViewChild('host', { static: true }) private hostRef!: ElementRef<HTMLDivElement>;
  @ViewChild('canvas', { static: true }) private canvasRef!: ElementRef<HTMLCanvasElement>;

  private readonly marcacaoService = inject(MarcacaoCorporalService);

  private pacienteIdValor: string | null = null;
  private modelo: THREE.Object3D | null = null;
  private caixaModelo: THREE.Box3 | null = null;
  private readonly marcadoresGrupo = new THREE.Group();

  private scene!: THREE.Scene;
  private camera!: THREE.PerspectiveCamera;
  private renderer!: THREE.WebGLRenderer;
  private controls!: OrbitControls;
  private raycaster!: THREE.Raycaster;
  private resizeObserver?: ResizeObserver;
  private frameId = 0;
  private pontoPendente: { x: number; y: number } | null = null;

  protected readonly carregando = signal(true);
  protected readonly erro = signal(false);
  protected readonly expandido = signal(false);
  protected readonly editavel = signal(false);
  protected readonly marcacoes = signal<MarcacaoCorporal[]>([]);
  protected readonly selecionado = signal<BadgeSelecionado | null>(null);
  protected readonly novaDescricao = signal('');
  protected readonly salvando = signal(false);

  @Input({ required: true })
  set pacienteId(valor: string) {
    this.pacienteIdValor = valor;
    this.carregarMarcacoes();
  }

  @Input()
  set podeEditar(valor: boolean | string) {
    this.editavel.set(valor === '' || valor === true || valor === 'true');
  }

  ngAfterViewInit(): void {
    this.iniciar();
  }

  ngOnDestroy(): void {
    cancelAnimationFrame(this.frameId);
    this.resizeObserver?.disconnect();
    this.controls?.dispose();
    this.renderer?.dispose();
  }

  protected alternarExpandido(): void {
    this.expandido.update((v) => !v);
    this.selecionado.set(null);
    requestAnimationFrame(() => this.ajustarTamanho());
  }

  protected zoom(fator: number): void {
    if (!this.controls) return;
    const direcao = new THREE.Vector3().subVectors(this.camera.position, this.controls.target);
    const distanciaAtual = direcao.length();
    const novaDistancia = THREE.MathUtils.clamp(distanciaAtual * fator, this.controls.minDistance, this.controls.maxDistance);
    direcao.setLength(novaDistancia);
    this.camera.position.copy(this.controls.target).add(direcao);
    this.controls.update();
  }

  protected fecharBadge(): void {
    this.selecionado.set(null);
    this.novaDescricao.set('');
    this.pontoPendente = null;
  }

  protected async salvarNovoPin(): Promise<void> {
    const texto = this.novaDescricao().trim();
    const ponto = this.pontoPendente;
    if (!texto || !ponto || !this.pacienteIdValor) return;

    this.salvando.set(true);
    try {
      await firstValueFrom(this.marcacaoService.criar(this.pacienteIdValor, texto, ponto.x, ponto.y));
      this.fecharBadge();
      await this.carregarMarcacoes();
    } finally {
      this.salvando.set(false);
    }
  }

  protected async removerMarcacao(): Promise<void> {
    const sel = this.selecionado();
    if (!sel || !sel.id || !this.pacienteIdValor) return;
    this.salvando.set(true);
    try {
      await firstValueFrom(this.marcacaoService.remover(this.pacienteIdValor, sel.id));
      this.fecharBadge();
      await this.carregarMarcacoes();
    } finally {
      this.salvando.set(false);
    }
  }

  private async carregarMarcacoes(): Promise<void> {
    if (!this.pacienteIdValor) return;
    try {
      const lista = await firstValueFrom(this.marcacaoService.listarPorPaciente(this.pacienteIdValor));
      this.marcacoes.set(lista);
      this.desenharMarcadores();
    } catch {
      // silencioso: card ainda funciona sem marcações carregadas
    }
  }

  private async iniciar(): Promise<void> {
    const host = this.hostRef.nativeElement;
    const canvas = this.canvasRef.nativeElement;

    this.scene = new THREE.Scene();
    this.camera = new THREE.PerspectiveCamera(35, 1, 0.05, 100);

    this.renderer = new THREE.WebGLRenderer({ canvas, antialias: true, alpha: true });
    this.renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    this.renderer.outputColorSpace = THREE.SRGBColorSpace;

    this.scene.add(new THREE.HemisphereLight(0xffffff, 0x9aa5c9, 1.15));
    const dirLight = new THREE.DirectionalLight(0xffffff, 1.4);
    dirLight.position.set(1.5, 3, 2.5);
    this.scene.add(dirLight);

    this.controls = new OrbitControls(this.camera, this.renderer.domElement);
    this.controls.enableDamping = true;
    this.controls.dampingFactor = 0.08;
    this.controls.minPolarAngle = Math.PI / 4;
    this.controls.maxPolarAngle = Math.PI - Math.PI / 4;
    this.controls.enablePan = false;
    this.controls.rotateSpeed = 0.7;

    this.raycaster = new THREE.Raycaster();
    this.scene.add(this.marcadoresGrupo);

    this.resizeObserver = new ResizeObserver(() => this.ajustarTamanho());
    this.resizeObserver.observe(host);
    this.ajustarTamanho();

    canvas.addEventListener('click', (evento) => this.aoClicar(evento));

    try {
      const loader = new GLTFLoader();
      const gltf = await loader.loadAsync(MODELO_URL);
      this.modelo = gltf.scene;
      this.enquadrarModelo(this.modelo);
      this.scene.add(this.modelo);
      this.desenharMarcadores();
      this.carregando.set(false);
    } catch {
      this.erro.set(true);
      this.carregando.set(false);
    }

    this.animar();
  }

  private enquadrarModelo(modelo: THREE.Object3D): void {
    const caixa = new THREE.Box3().setFromObject(modelo);
    const tamanho = caixa.getSize(new THREE.Vector3());
    const centro = caixa.getCenter(new THREE.Vector3());
    modelo.position.sub(centro);

    const maiorDimensao = Math.max(tamanho.x, tamanho.y, tamanho.z) || 1;
    const fovRad = (this.camera.fov * Math.PI) / 180;
    let distancia = Math.abs(maiorDimensao / 2 / Math.tan(fovRad / 2));
    distancia *= 1.7;

    this.camera.position.set(0, tamanho.y * 0.05, distancia);
    this.camera.near = distancia / 100;
    this.camera.far = distancia * 50;
    this.camera.updateProjectionMatrix();

    this.controls.target.set(0, tamanho.y * 0.05, 0);
    this.controls.minDistance = distancia * 0.45;
    this.controls.maxDistance = distancia * 2.2;
    this.controls.update();

    this.caixaModelo = new THREE.Box3().setFromObject(modelo);
  }

  private desenharMarcadores(): void {
    if (!this.caixaModelo) return;
    this.marcadoresGrupo.clear();
    const caixa = this.caixaModelo;
    const largura = caixa.max.x - caixa.min.x;
    const altura = caixa.max.y - caixa.min.y;
    const profundidade = caixa.max.z - caixa.min.z;
    const raio = Math.max(largura, altura) * 0.02;

    for (const marcacao of this.marcacoes()) {
      const worldX = caixa.min.x + (marcacao.posicaoX / 100) * largura;
      const worldY = caixa.max.y - (marcacao.posicaoY / 100) * altura;
      const worldZ = caixa.max.z - profundidade * 0.15;

      const cor = new THREE.Color(COR_PIN);
      const esfera = new THREE.Mesh(
        new THREE.SphereGeometry(raio, 20, 20),
        new THREE.MeshStandardMaterial({ color: cor, emissive: cor, emissiveIntensity: 0.6, roughness: 0.35 }),
      );
      esfera.position.set(worldX, worldY, worldZ);
      esfera.userData = { marcacaoId: marcacao.id, descricao: marcacao.descricao };

      const halo = new THREE.Mesh(
        new THREE.SphereGeometry(raio * 1.9, 16, 16),
        new THREE.MeshBasicMaterial({ color: cor, transparent: true, opacity: 0.22 }),
      );
      esfera.add(halo);
      this.marcadoresGrupo.add(esfera);
    }
  }

  private aoClicar(evento: MouseEvent): void {
    const canvas = this.canvasRef.nativeElement;
    const retangulo = canvas.getBoundingClientRect();
    const ponteiro = new THREE.Vector2(
      ((evento.clientX - retangulo.left) / retangulo.width) * 2 - 1,
      -((evento.clientY - retangulo.top) / retangulo.height) * 2 + 1,
    );
    this.raycaster.setFromCamera(ponteiro, this.camera);

    const alvosMarcadores = this.marcadoresGrupo.children.filter((f: THREE.Object3D) => f.type === 'Mesh');
    const hitMarcador = this.raycaster.intersectObjects(alvosMarcadores, false)[0];
    if (hitMarcador) {
      const dados = hitMarcador.object.userData as { marcacaoId: string; descricao: string };
      this.selecionado.set({
        id: dados.marcacaoId,
        titulo: dados.descricao,
        x: evento.clientX - retangulo.left,
        y: evento.clientY - retangulo.top,
        novo: false,
      });
      return;
    }

    if (!this.editavel() || !this.modelo || !this.caixaModelo) {
      this.selecionado.set(null);
      return;
    }

    const hitCorpo = this.raycaster.intersectObject(this.modelo, true)[0];
    if (!hitCorpo) {
      this.selecionado.set(null);
      return;
    }

    const caixa = this.caixaModelo;
    const largura = caixa.max.x - caixa.min.x;
    const altura = caixa.max.y - caixa.min.y;
    const posicaoX = THREE.MathUtils.clamp(((hitCorpo.point.x - caixa.min.x) / largura) * 100, 0, 100);
    const posicaoY = THREE.MathUtils.clamp(((caixa.max.y - hitCorpo.point.y) / altura) * 100, 0, 100);

    this.pontoPendente = { x: posicaoX, y: posicaoY };
    this.novaDescricao.set('');
    this.selecionado.set({
      id: null,
      titulo: 'Novo ponto',
      x: evento.clientX - retangulo.left,
      y: evento.clientY - retangulo.top,
      novo: true,
    });
  }

  private ajustarTamanho(): void {
    if (!this.renderer || !this.hostRef) return;
    const host = this.hostRef.nativeElement;
    const largura = host.clientWidth;
    const altura = host.clientHeight;
    if (largura === 0 || altura === 0) return;

    this.renderer.setSize(largura, altura, false);
    this.camera.aspect = largura / altura;
    this.camera.updateProjectionMatrix();
  }

  private animar = (): void => {
    this.frameId = requestAnimationFrame(this.animar);
    this.controls?.update();
    if (this.renderer && this.scene && this.camera) {
      this.renderer.render(this.scene, this.camera);
    }
  };
}
