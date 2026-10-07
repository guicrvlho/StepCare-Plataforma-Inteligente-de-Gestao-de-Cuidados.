import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { CuidadorService } from '../../core/services/cuidador.service';
import { PacienteService } from '../../core/services/paciente.service';
import { TurnoService } from '../../core/services/turno.service';
import { Usuario } from '../../core/models/usuario.model';
import { ConviteCuidador } from '../../core/models/convite.model';

type Filtro = 'todos' | 'em-turno' | 'sem-turno' | 'pendentes';
type Visualizacao = 'grade' | 'lista';

interface CardPessoa {
  tipo: 'familia' | 'cuidador' | 'convite';
  id: string;
  nome: string;
  meta: string;
  tag: { texto: string; cor: string };
  flag: { texto: string; cor: string };
  linhaLabel: string;
  linhaValor: string;
  email: string | null;
  pacienteId: string | null;
}

@Component({
  selector: 'app-cuidadores',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './cuidadores.component.html',
  styleUrl: './cuidadores.component.scss',
})
export class CuidadoresComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly cuidadorService = inject(CuidadorService);
  private readonly pacienteService = inject(PacienteService);
  private readonly turnoService = inject(TurnoService);
  private readonly fb = inject(FormBuilder);

  protected readonly cuidadores = signal<Usuario[]>([]);
  protected readonly convites = signal<ConviteCuidador[]>([]);
  protected readonly vinculosPorCuidador = signal<Map<string, { id: string; nome: string }[]>>(new Map());
  protected readonly turnoPorCuidador = signal<Map<string, { pacienteNome: string; pacienteId: string }>>(new Map());

  protected readonly carregando = signal(true);
  protected readonly erro = signal<string | null>(null);
  protected readonly mostrarFormConvite = signal(false);
  protected readonly mostrarFormCuidador = signal(false);
  protected readonly salvandoCuidador = signal(false);
  protected readonly pacientesLista = signal<{ id: string; nome: string }[]>([]);

  protected readonly busca = signal('');
  protected readonly filtro = signal<Filtro>('todos');
  protected readonly visualizacao = signal<Visualizacao>('grade');

  readonly formConvite = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
  });

  readonly formCuidador = this.fb.nonNullable.group({
    nome: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    senha: ['', [Validators.required, Validators.minLength(6)]],
    telefone: [''],
    pacienteIds: [[] as string[]],
  });

  protected readonly cards = computed<CardPessoa[]>(() => {
    const vinculos = this.vinculosPorCuidador();
    const turnos = this.turnoPorCuidador();
    const usuarioAtual = this.authService.usuarioAtual();

    const cartaoFamilia: CardPessoa[] = usuarioAtual
      ? [
          {
            tipo: 'familia',
            id: usuarioAtual.id,
            nome: usuarioAtual.nome,
            meta: usuarioAtual.email,
            tag: { texto: usuarioAtual.rolePrincipal === 'ADMIN_ORG' ? 'ADMIN DA ORGANIZAÇÃO' : 'RESPONSÁVEL', cor: 'blue' },
            flag: { texto: 'Família', cor: 'brand' },
            linhaLabel: 'Pacientes',
            linhaValor: `${this.pacientesTotal()} sob cuidado`,
            email: usuarioAtual.email,
            pacienteId: null,
          },
        ]
      : [];

    const cartoesCuidadores: CardPessoa[] = this.cuidadores().map((c) => {
      const turno = turnos.get(c.id);
      const pacientesVinculados = vinculos.get(c.id) ?? [];
      return {
        tipo: 'cuidador',
        id: c.id,
        nome: c.nome,
        meta: c.email,
        tag: pacientesVinculados.length > 0
          ? { texto: `${pacientesVinculados.length} PACIENTE${pacientesVinculados.length > 1 ? 'S' : ''} VINCULADO${pacientesVinculados.length > 1 ? 'S' : ''}`, cor: 'blue' }
          : { texto: 'SEM PACIENTE VINCULADO', cor: 'gray' },
        flag: turno ? { texto: 'Em turno', cor: 'blue' } : { texto: 'Sem turno agora', cor: 'gray' },
        linhaLabel: 'Paciente(s)',
        linhaValor: pacientesVinculados.length > 0 ? pacientesVinculados.map((p) => p.nome).join(', ') : 'Nenhum paciente vinculado',
        email: c.email,
        pacienteId: turno?.pacienteId ?? pacientesVinculados[0]?.id ?? null,
      };
    });

    const cartoesConvites: CardPessoa[] = this.convites()
      .filter((conv) => conv.status === 'PENDENTE')
      .map((conv) => ({
        tipo: 'convite',
        id: conv.id,
        nome: conv.email,
        meta: 'Convite de cuidador · aguardando aceite',
        tag: { texto: 'CONVITE PENDENTE', cor: 'amber' },
        flag: { texto: 'Convite pendente', cor: 'amber' },
        linhaLabel: 'Expira em',
        linhaValor: new Date(conv.expiraEm).toLocaleDateString('pt-BR'),
        email: conv.email,
        pacienteId: null,
      }));

    return [...cartaoFamilia, ...cartoesCuidadores, ...cartoesConvites];
  });

  protected readonly cardsFiltrados = computed(() => {
    const termo = this.busca().trim().toLowerCase();
    const filtro = this.filtro();
    return this.cards()
      .filter((c) => !termo || c.nome.toLowerCase().includes(termo) || c.meta.toLowerCase().includes(termo))
      .filter((c) => {
        if (filtro === 'em-turno') {
          return c.tipo === 'cuidador' && c.flag.texto === 'Em turno';
        }
        if (filtro === 'sem-turno') {
          return c.tipo === 'cuidador' && c.flag.texto !== 'Em turno';
        }
        if (filtro === 'pendentes') {
          return c.tipo === 'convite';
        }
        return true;
      });
  });

  private readonly pacientesTotal = signal(0);

  ngOnInit(): void {
    this.carregar();
  }

  private carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    Promise.all([
      firstValueFrom(this.cuidadorService.listarCuidadoresDaFamilia()),
      firstValueFrom(this.cuidadorService.listarConvites()),
      firstValueFrom(this.pacienteService.listar()),
    ])
      .then(async ([cuidadores, convites, pacientes]) => {
        this.cuidadores.set(cuidadores);
        this.convites.set(convites);
        this.pacientesTotal.set(pacientes.length);
        this.pacientesLista.set(pacientes.map((p) => ({ id: p.id, nome: p.nome })));
        await this.carregarCoberturaEVinculos(pacientes.map((p) => ({ id: p.id, nome: p.nome })));
      })
      .catch(() => this.erro.set('Não foi possível carregar os cuidadores.'))
      .finally(() => this.carregando.set(false));
  }

  private async carregarCoberturaEVinculos(pacientes: { id: string; nome: string }[]): Promise<void> {
    const vinculos = new Map<string, { id: string; nome: string }[]>();
    const turnos = new Map<string, { pacienteNome: string; pacienteId: string }>();

    await Promise.all(
      pacientes.map(async (paciente) => {
        const [vinculosPaciente, turnosAbertos] = await Promise.all([
          firstValueFrom(this.cuidadorService.listarVinculosDoPaciente(paciente.id)).catch(() => []),
          firstValueFrom(this.turnoService.listarPorPaciente(paciente.id, 'ABERTO')).catch(() => []),
        ]);

        for (const vinculo of vinculosPaciente) {
          if (!vinculo.ativo) {
            continue;
          }
          const lista = vinculos.get(vinculo.cuidadorId) ?? [];
          lista.push({ id: paciente.id, nome: paciente.nome });
          vinculos.set(vinculo.cuidadorId, lista);
        }

        for (const turno of turnosAbertos) {
          turnos.set(turno.cuidadorId, { pacienteNome: paciente.nome, pacienteId: paciente.id });
        }
      }),
    );

    this.vinculosPorCuidador.set(vinculos);
    this.turnoPorCuidador.set(turnos);
  }

  async enviarConvite(): Promise<void> {
    if (this.formConvite.invalid) {
      return;
    }
    this.erro.set(null);
    try {
      await firstValueFrom(this.cuidadorService.convidar(this.formConvite.getRawValue().email));
      this.formConvite.reset();
      this.mostrarFormConvite.set(false);
      this.carregar();
    } catch {
      this.erro.set('Não foi possível enviar o convite (talvez já exista um convite ou cuidador com este e-mail).');
    }
  }

  abrirFormCuidador(): void {
    this.erro.set(null);
    this.mostrarFormConvite.set(false);
    this.mostrarFormCuidador.set(!this.mostrarFormCuidador());
  }

  alternarPaciente(pacienteId: string, marcado: boolean): void {
    const atuais = this.formCuidador.getRawValue().pacienteIds;
    const novos = marcado ? [...atuais, pacienteId] : atuais.filter((id) => id !== pacienteId);
    this.formCuidador.patchValue({ pacienteIds: novos });
  }

  async salvarCuidador(): Promise<void> {
    if (this.formCuidador.invalid) {
      this.formCuidador.markAllAsTouched();
      return;
    }
    this.salvandoCuidador.set(true);
    this.erro.set(null);
    const v = this.formCuidador.getRawValue();
    try {
      await firstValueFrom(
        this.cuidadorService.criarCuidador({
          nome: v.nome,
          email: v.email,
          senha: v.senha,
          telefone: v.telefone || null,
          pacienteIds: v.pacienteIds,
        }),
      );
      this.formCuidador.reset({ nome: '', email: '', senha: '', telefone: '', pacienteIds: [] });
      this.mostrarFormCuidador.set(false);
      this.carregar();
    } catch (e) {
      const mensagem = (e as { error?: { message?: string } }).error?.message;
      this.erro.set(mensagem ?? 'Não foi possível cadastrar o cuidador.');
    } finally {
      this.salvandoCuidador.set(false);
    }
  }
}
