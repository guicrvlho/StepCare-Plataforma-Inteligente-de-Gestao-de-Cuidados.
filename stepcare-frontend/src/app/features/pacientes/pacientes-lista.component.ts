import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { PacienteService } from '../../core/services/paciente.service';
import { TurnoService } from '../../core/services/turno.service';
import { Paciente } from '../../core/models/paciente.model';
import { calcularIdade } from '../../core/utils/data.util';
import { extrairTelefone } from '../../core/utils/telefone.util';

type Filtro = 'todos' | 'atendimento' | 'sem-cobertura';
type Visualizacao = 'grade' | 'lista';

const TAG_MODULO: Record<Paciente['moduloAtivo'], { texto: string; cor: string }> = {
  IDOSO: { texto: 'IDOSO', cor: 'blue' },
  TEA: { texto: 'TEA', cor: 'violet' },
  AMBOS: { texto: 'IDOSO + TEA', cor: 'amber' },
};

@Component({
  selector: 'app-pacientes-lista',
  standalone: true,
  imports: [RouterLink, ReactiveFormsModule],
  templateUrl: './pacientes-lista.component.html',
  styleUrl: './pacientes-lista.component.scss',
})
export class PacientesListaComponent implements OnInit {
  private readonly pacienteService = inject(PacienteService);
  private readonly turnoService = inject(TurnoService);
  private readonly fb = inject(FormBuilder);

  protected readonly pacientes = signal<Paciente[]>([]);
  protected readonly pacientesEmAtendimento = signal<Set<string>>(new Set());
  protected readonly carregando = signal(true);
  protected readonly erro = signal<string | null>(null);
  protected readonly mostrarFormulario = signal(false);

  protected readonly busca = signal('');
  protected readonly filtro = signal<Filtro>('todos');
  protected readonly visualizacao = signal<Visualizacao>('grade');

  readonly form = this.fb.nonNullable.group({
    nome: ['', Validators.required],
    dataNascimento: ['', Validators.required],
    moduloAtivo: ['IDOSO' as 'IDOSO' | 'TEA' | 'AMBOS', Validators.required],
    contatoEmergencia: [''],
    alergias: [''],
    fobias: [''],
    medicoResponsavel: [''],
  });

  protected readonly pacientesFiltrados = computed(() => {
    const termo = this.busca().trim().toLowerCase();
    const emAtendimento = this.pacientesEmAtendimento();
    return this.pacientes()
      .filter((p) => !termo || p.nome.toLowerCase().includes(termo))
      .filter((p) => {
        if (this.filtro() === 'atendimento') {
          return emAtendimento.has(p.id);
        }
        if (this.filtro() === 'sem-cobertura') {
          return !emAtendimento.has(p.id);
        }
        return true;
      });
  });

  protected readonly totalEmAtendimento = computed(() => this.pacientesEmAtendimento().size);

  ngOnInit(): void {
    this.carregar();
  }

  private carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    this.pacienteService.listar().subscribe({
      next: async (pacientes) => {
        this.pacientes.set(pacientes);
        this.carregando.set(false);
        await this.carregarCobertura(pacientes);
      },
      error: () => {
        this.erro.set('Não foi possível carregar os pacientes.');
        this.carregando.set(false);
      },
    });
  }

  private async carregarCobertura(pacientes: Paciente[]): Promise<void> {
    const resultados = await Promise.all(
      pacientes.map((p) =>
        firstValueFrom(this.turnoService.listarPorPaciente(p.id, 'ABERTO'))
          .then((turnos) => (turnos.length > 0 ? p.id : null))
          .catch(() => null),
      ),
    );
    this.pacientesEmAtendimento.set(new Set(resultados.filter((id): id is string => id !== null)));
  }

  protected idade(paciente: Paciente): number {
    return calcularIdade(paciente.dataNascimento);
  }

  protected tagModulo(paciente: Paciente) {
    return TAG_MODULO[paciente.moduloAtivo];
  }

  protected emAtendimento(paciente: Paciente): boolean {
    return this.pacientesEmAtendimento().has(paciente.id);
  }

  protected telefone(paciente: Paciente): string | null {
    return extrairTelefone(paciente.contatoEmergencia);
  }

  async salvar(): Promise<void> {
    if (this.form.invalid) {
      return;
    }
    this.erro.set(null);
    try {
      await firstValueFrom(this.pacienteService.criar(this.form.getRawValue()));
      this.form.reset({ moduloAtivo: 'IDOSO' });
      this.mostrarFormulario.set(false);
      this.carregar();
    } catch {
      this.erro.set('Não foi possível cadastrar o paciente. Confira os campos obrigatórios.');
    }
  }
}
