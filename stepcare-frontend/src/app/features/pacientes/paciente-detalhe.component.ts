import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { PacienteService } from '../../core/services/paciente.service';
import { MedicamentoService } from '../../core/services/medicamento.service';
import { CuidadorService } from '../../core/services/cuidador.service';
import { Paciente } from '../../core/models/paciente.model';
import { Medicamento } from '../../core/models/medicamento.model';
import { CuidadorPaciente } from '../../core/models/cuidador-paciente.model';
import { Usuario } from '../../core/models/usuario.model';

@Component({
  selector: 'app-paciente-detalhe',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './paciente-detalhe.component.html',
  styleUrl: './paciente-detalhe.component.scss',
})
export class PacienteDetalheComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly pacienteService = inject(PacienteService);
  private readonly medicamentoService = inject(MedicamentoService);
  private readonly cuidadorService = inject(CuidadorService);
  private readonly fb = inject(FormBuilder);

  private pacienteId!: string;

  readonly paciente = signal<Paciente | null>(null);
  readonly medicamentos = signal<Medicamento[]>([]);
  readonly vinculos = signal<CuidadorPaciente[]>([]);
  readonly cuidadoresDaFamilia = signal<Usuario[]>([]);
  readonly carregando = signal(true);
  readonly erro = signal<string | null>(null);

  readonly mostrarFormMedicamento = signal(false);
  readonly mostrarFormVinculo = signal(false);

  readonly formMedicamento = this.fb.nonNullable.group({
    nome: ['', Validators.required],
    dosagem: ['', Validators.required],
    via: [''],
    horarios: ['', Validators.required],
    exigeFoto: [false],
    quantidadeInicial: [0, [Validators.required, Validators.min(0)]],
    quantidadeMinimaAlerta: [0, [Validators.required, Validators.min(0)]],
    unidade: ['comprimido', Validators.required],
  });

  readonly formVinculo = this.fb.nonNullable.group({
    cuidadorId: ['', Validators.required],
  });

  ngOnInit(): void {
    this.pacienteId = this.route.snapshot.paramMap.get('id')!;
    this.carregarTudo();
  }

  private carregarTudo(): void {
    this.carregando.set(true);
    this.erro.set(null);
    Promise.all([
      firstValueFrom(this.pacienteService.buscar(this.pacienteId)),
      firstValueFrom(this.medicamentoService.listarPorPaciente(this.pacienteId)),
      firstValueFrom(this.cuidadorService.listarVinculosDoPaciente(this.pacienteId)),
      firstValueFrom(this.cuidadorService.listarCuidadoresDaFamilia()),
    ])
      .then(([paciente, medicamentos, vinculos, cuidadores]) => {
        this.paciente.set(paciente);
        this.medicamentos.set(medicamentos);
        this.vinculos.set(vinculos);
        this.cuidadoresDaFamilia.set(cuidadores);
      })
      .catch(() => this.erro.set('Não foi possível carregar os dados do paciente.'))
      .finally(() => this.carregando.set(false));
  }

  async salvarMedicamento(): Promise<void> {
    if (this.formMedicamento.invalid) {
      return;
    }
    const valores = this.formMedicamento.getRawValue();
    const horarios = valores.horarios
      .split(',')
      .map((h) => h.trim())
      .filter((h) => h.length > 0)
      .map((h) => (h.length === 5 ? `${h}:00` : h));

    try {
      await firstValueFrom(
        this.medicamentoService.criar(this.pacienteId, {
          nome: valores.nome,
          dosagem: valores.dosagem,
          via: valores.via || null,
          horarios,
          exigeFoto: valores.exigeFoto,
          quantidadeInicial: Number(valores.quantidadeInicial),
          quantidadeMinimaAlerta: Number(valores.quantidadeMinimaAlerta),
          unidade: valores.unidade,
        }),
      );
      this.formMedicamento.reset({
        exigeFoto: false,
        quantidadeInicial: 0,
        quantidadeMinimaAlerta: 0,
        unidade: 'comprimido',
      });
      this.mostrarFormMedicamento.set(false);
      this.carregarTudo();
    } catch {
      this.erro.set('Não foi possível cadastrar o medicamento. Confira os horários (ex.: 08:00, 20:00).');
    }
  }

  async inativarMedicamento(id: string): Promise<void> {
    try {
      await firstValueFrom(this.medicamentoService.inativar(id));
      this.carregarTudo();
    } catch {
      this.erro.set('Não foi possível remover o medicamento.');
    }
  }

  async vincularCuidador(): Promise<void> {
    if (this.formVinculo.invalid) {
      return;
    }
    try {
      await firstValueFrom(this.cuidadorService.vincular(this.pacienteId, this.formVinculo.getRawValue().cuidadorId));
      this.formVinculo.reset();
      this.mostrarFormVinculo.set(false);
      this.carregarTudo();
    } catch {
      this.erro.set('Não foi possível vincular este cuidador (talvez já esteja vinculado).');
    }
  }

  async desvincularCuidador(cuidadorId: string): Promise<void> {
    try {
      await firstValueFrom(this.cuidadorService.desvincular(this.pacienteId, cuidadorId));
      this.carregarTudo();
    } catch {
      this.erro.set('Não foi possível desvincular este cuidador.');
    }
  }
}
