import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { CuidadorService } from '../../core/services/cuidador.service';
import { PacienteService } from '../../core/services/paciente.service';
import { EscalaService } from '../../core/services/escala.service';
import { Usuario } from '../../core/models/usuario.model';
import { Paciente } from '../../core/models/paciente.model';
import { EscalaTurno } from '../../core/models/escala.model';

type Modo = 'cuidador' | 'paciente';

interface Linha {
  id: string;
  nome: string;
  porDia: Map<string, EscalaTurno[]>;
}

interface Dia {
  data: Date;
  chave: string;
  rotulo: string;
  numero: number;
  hoje: boolean;
}

@Component({
  selector: 'app-escalas',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './escalas.component.html',
  styleUrl: './escalas.component.scss',
})
export class EscalasComponent implements OnInit {
  private readonly cuidadorService = inject(CuidadorService);
  private readonly pacienteService = inject(PacienteService);
  private readonly escalaService = inject(EscalaService);
  private readonly fb = inject(FormBuilder);

  protected readonly cuidadores = signal<Usuario[]>([]);
  protected readonly pacientes = signal<Paciente[]>([]);
  protected readonly escalas = signal<EscalaTurno[]>([]);

  protected readonly carregando = signal(true);
  protected readonly erro = signal<string | null>(null);
  protected readonly salvando = signal(false);

  protected readonly modo = signal<Modo>('cuidador');
  protected readonly inicioSemana = signal<Date>(EscalasComponent.segundaFeira(new Date()));
  protected readonly mostrarForm = signal(false);
  /** Id do turno em edição; null quando o formulário cria um turno novo. */
  protected readonly editandoId = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    cuidadorId: ['', Validators.required],
    pacienteId: ['', Validators.required],
    data: ['', Validators.required],
    horaInicio: ['08:00', Validators.required],
    horaFim: ['14:00', Validators.required],
    observacao: [''],
    repetirSemanas: [0, [Validators.min(0), Validators.max(52)]],
  });

  protected readonly dias = computed<Dia[]>(() => {
    const base = this.inicioSemana();
    const hoje = EscalasComponent.chaveDia(new Date());
    const nomes = ['Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb', 'Dom'];
    return Array.from({ length: 7 }, (_, i) => {
      const d = new Date(base);
      d.setDate(base.getDate() + i);
      const chave = EscalasComponent.chaveDia(d);
      return { data: d, chave, rotulo: nomes[i], numero: d.getDate(), hoje: chave === hoje };
    });
  });

  /** Mesma informação da tabela, mas achatada por dia — usada na visão de agenda no mobile. */
  protected readonly agenda = computed(() =>
    this.dias().map((d) => ({
      dia: d,
      itens: this.linhas()
        .flatMap((l) => (l.porDia.get(d.chave) ?? []).map((e) => ({ linhaNome: l.nome, escala: e })))
        .sort((a, b) => a.escala.inicio.localeCompare(b.escala.inicio)),
    })),
  );

  protected readonly rotuloSemana = computed(() => {
    const dias = this.dias();
    const ini = dias[0].data;
    const fim = dias[6].data;
    const fmt = (d: Date) => d.toLocaleDateString('pt-BR', { day: '2-digit', month: 'short' });
    return `${fmt(ini)} – ${fmt(fim)} de ${fim.getFullYear()}`;
  });

  protected readonly linhas = computed<Linha[]>(() => {
    const modo = this.modo();
    const escalas = this.escalas();
    const base: { id: string; nome: string }[] =
      modo === 'cuidador'
        ? this.cuidadores().map((c) => ({ id: c.id, nome: c.nome }))
        : this.pacientes().map((p) => ({ id: p.id, nome: p.nome }));

    return base.map((item) => {
      const porDia = new Map<string, EscalaTurno[]>();
      for (const e of escalas) {
        const pertence = modo === 'cuidador' ? e.cuidadorId === item.id : e.pacienteId === item.id;
        if (!pertence) {
          continue;
        }
        const chave = EscalasComponent.chaveDia(new Date(e.inicio));
        const lista = porDia.get(chave) ?? [];
        lista.push(e);
        porDia.set(chave, lista);
      }
      return { id: item.id, nome: item.nome, porDia };
    });
  });

  ngOnInit(): void {
    this.carregar();
  }

  private carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    const dias = this.dias();
    const de = new Date(dias[0].data);
    de.setHours(0, 0, 0, 0);
    const ate = new Date(dias[6].data);
    ate.setHours(23, 59, 59, 999);

    Promise.all([
      firstValueFrom(this.cuidadorService.listarCuidadoresDaFamilia()),
      firstValueFrom(this.pacienteService.listar()),
      firstValueFrom(this.escalaService.listar({ de: de.toISOString(), ate: ate.toISOString() })),
    ])
      .then(([cuidadores, pacientes, escalas]) => {
        this.cuidadores.set(cuidadores);
        this.pacientes.set(pacientes);
        this.escalas.set(escalas);
      })
      .catch(() => this.erro.set('Não foi possível carregar a escala.'))
      .finally(() => this.carregando.set(false));
  }

  protected semanaAnterior(): void {
    const d = new Date(this.inicioSemana());
    d.setDate(d.getDate() - 7);
    this.inicioSemana.set(d);
    this.carregar();
  }

  protected semanaProxima(): void {
    const d = new Date(this.inicioSemana());
    d.setDate(d.getDate() + 7);
    this.inicioSemana.set(d);
    this.carregar();
  }

  protected semanaAtual(): void {
    this.inicioSemana.set(EscalasComponent.segundaFeira(new Date()));
    this.carregar();
  }

  protected temPreRequisitos(): boolean {
    return this.cuidadores().length > 0 && this.pacientes().length > 0;
  }

  /** Abre o formulário preenchido com um turno existente para edição. */
  protected editarTurno(escala: EscalaTurno): void {
    this.erro.set(null);
    const inicio = new Date(escala.inicio);
    const doisDigitos = (n: number) => String(n).padStart(2, '0');
    const horaLocal = (d: Date) => `${doisDigitos(d.getHours())}:${doisDigitos(d.getMinutes())}`;
    this.form.reset({
      cuidadorId: escala.cuidadorId,
      pacienteId: escala.pacienteId,
      data: EscalasComponent.chaveDia(inicio),
      horaInicio: horaLocal(inicio),
      horaFim: horaLocal(new Date(escala.fim)),
      observacao: escala.observacao ?? '',
      repetirSemanas: 0,
    });
    this.editandoId.set(escala.id);
    this.mostrarForm.set(true);
  }

  protected abrirForm(linhaId?: string, diaChave?: string): void {
    this.erro.set(null);
    this.editandoId.set(null);
    this.form.reset({
      cuidadorId: '',
      pacienteId: '',
      data: diaChave ?? this.dias()[0].chave,
      horaInicio: '08:00',
      horaFim: '14:00',
      observacao: '',
      repetirSemanas: 0,
    });
    if (linhaId) {
      if (this.modo() === 'cuidador') {
        this.form.patchValue({ cuidadorId: linhaId });
      } else {
        this.form.patchValue({ pacienteId: linhaId });
      }
    }
    this.mostrarForm.set(true);
  }

  protected fecharForm(): void {
    this.mostrarForm.set(false);
  }

  protected async salvar(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const inicio = new Date(`${v.data}T${v.horaInicio}:00`);
    const fim = new Date(`${v.data}T${v.horaFim}:00`);
    if (fim.getTime() === inicio.getTime()) {
      this.erro.set('O horário de início e o de fim não podem ser iguais.');
      return;
    }
    // Plantão noturno (ex.: 19:00–07:00): fim antes do início termina no dia seguinte.
    if (fim < inicio) {
      fim.setDate(fim.getDate() + 1);
    }

    this.salvando.set(true);
    this.erro.set(null);
    const payload = {
      cuidadorId: v.cuidadorId,
      pacienteId: v.pacienteId,
      inicio: inicio.toISOString(),
      fim: fim.toISOString(),
      observacao: v.observacao || null,
    };
    const editandoId = this.editandoId();
    try {
      if (editandoId) {
        await firstValueFrom(this.escalaService.atualizar(editandoId, payload));
      } else {
        await firstValueFrom(this.escalaService.criar({ ...payload, repetirSemanas: v.repetirSemanas ?? 0 }));
      }
      this.mostrarForm.set(false);
      this.carregar();
    } catch {
      this.erro.set('Não foi possível salvar o turno.');
    } finally {
      this.salvando.set(false);
    }
  }

  protected async excluir(escala: EscalaTurno): Promise<void> {
    try {
      await firstValueFrom(this.escalaService.excluir(escala.id));
      this.escalas.update((lista) => lista.filter((e) => e.id !== escala.id));
    } catch {
      this.erro.set('Não foi possível excluir o turno.');
    }
  }

  protected hora(iso: string): string {
    return new Date(iso).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });
  }

  protected outroNome(e: EscalaTurno): string {
    return this.modo() === 'cuidador' ? e.pacienteNome : e.cuidadorNome;
  }

  private static segundaFeira(d: Date): Date {
    const x = new Date(d);
    const dow = (x.getDay() + 6) % 7; // 0 = segunda
    x.setDate(x.getDate() - dow);
    x.setHours(0, 0, 0, 0);
    return x;
  }

  private static chaveDia(d: Date): string {
    const ano = d.getFullYear();
    const mes = String(d.getMonth() + 1).padStart(2, '0');
    const dia = String(d.getDate()).padStart(2, '0');
    return `${ano}-${mes}-${dia}`;
  }
}
