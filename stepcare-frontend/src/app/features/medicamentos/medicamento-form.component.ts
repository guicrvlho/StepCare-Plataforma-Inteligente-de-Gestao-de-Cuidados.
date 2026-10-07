import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { PacienteService } from '../../core/services/paciente.service';
import { MedicamentoService } from '../../core/services/medicamento.service';
import { CategoriaMedicamento } from '../../core/models/medicamento.model';
import { motivoFormularioInvalido } from '../../core/utils/form.util';

const CATEGORIA_LABEL: Record<CategoriaMedicamento, string> = {
  CARDIOVASCULAR: 'Cardiovascular',
  DIABETES: 'Diabetes',
  DOR_E_SONO: 'Dor e sono',
  VITAMINAS: 'Vitaminas',
  CURATIVOS: 'Curativos',
  OUTRO: 'Outro',
};

@Component({
  selector: 'app-medicamento-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './medicamento-form.component.html',
  styleUrl: './medicamento-form.component.scss',
})
export class MedicamentoFormComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly pacienteService = inject(PacienteService);
  private readonly medicamentoService = inject(MedicamentoService);
  private readonly fb = inject(FormBuilder);

  private medicamentoId: string | null = null;
  private pacienteId: string | null = null;

  protected readonly categoriaLabel = CATEGORIA_LABEL;
  protected readonly categorias = Object.keys(CATEGORIA_LABEL) as CategoriaMedicamento[];

  protected readonly modo = signal<'criar' | 'editar'>('criar');
  protected readonly carregando = signal(true);
  protected readonly salvando = signal(false);
  protected readonly erro = signal<string | null>(null);
  /** Erro do botão Salvar: exibido junto às ações para ficar visível ao lado de quem clicou. */
  protected readonly erroEnvio = signal<string | null>(null);
  protected readonly pacienteNome = signal<string>('');

  protected readonly titulo = computed(() => (this.modo() === 'editar' ? 'Editar medicamento' : 'Novo medicamento'));

  readonly form = this.fb.nonNullable.group({
    nome: ['', Validators.required],
    dosagem: ['', Validators.required],
    via: [''],
    categoria: ['OUTRO' as CategoriaMedicamento, Validators.required],
    horarios: ['', Validators.required],
    exigeFoto: [false],
    quantidadeInicial: [0, [Validators.required, Validators.min(0)]],
    quantidadeMinimaAlerta: [0, [Validators.required, Validators.min(0)]],
    unidade: ['comprimido', Validators.required],
  });

  ngOnInit(): void {
    this.medicamentoId = this.route.snapshot.paramMap.get('id');
    if (this.medicamentoId) {
      this.modo.set('editar');
    }
    this.carregarContexto();
  }

  private async carregarContexto(): Promise<void> {
    this.carregando.set(true);
    this.erro.set(null);
    try {
      const pacientes = await firstValueFrom(this.pacienteService.listar());
      const paciente = pacientes[0] ?? null;
      if (!paciente) {
        this.erro.set('Cadastre um paciente antes de adicionar medicamentos.');
        return;
      }
      this.pacienteId = paciente.id;
      this.pacienteNome.set(paciente.nome);

      if (this.medicamentoId) {
        const medicamentos = await firstValueFrom(this.medicamentoService.listarPorPaciente(paciente.id));
        const medicamento = medicamentos.find((m) => m.id === this.medicamentoId);
        if (!medicamento) {
          this.erro.set('Medicamento não encontrado.');
          return;
        }
        this.form.patchValue({
          nome: medicamento.nome,
          dosagem: medicamento.dosagem,
          via: medicamento.via ?? '',
          categoria: medicamento.categoria,
          horarios: medicamento.horarios.join(', '),
          exigeFoto: medicamento.exigeFoto,
        });
      }
    } catch {
      this.erro.set('Não foi possível carregar os dados.');
    } finally {
      this.carregando.set(false);
    }
  }

  async salvar(): Promise<void> {
    if (!this.pacienteId) {
      return;
    }
    if (this.form.invalid) {
      this.erroEnvio.set(motivoFormularioInvalido(this.form));
      return;
    }
    const valores = this.form.getRawValue();
    const horarios = valores.horarios
      .split(',')
      .map((h) => h.trim())
      .filter((h) => h.length > 0)
      .map((h) => (h.length === 5 ? `${h}:00` : h));

    this.erroEnvio.set(null);
    this.salvando.set(true);
    try {
      if (this.medicamentoId) {
        await firstValueFrom(
          this.medicamentoService.atualizar(this.medicamentoId, {
            nome: valores.nome,
            dosagem: valores.dosagem,
            via: valores.via || null,
            categoria: valores.categoria,
            horarios,
            exigeFoto: valores.exigeFoto,
          }),
        );
      } else {
        await firstValueFrom(
          this.medicamentoService.criar(this.pacienteId, {
            nome: valores.nome,
            dosagem: valores.dosagem,
            via: valores.via || null,
            categoria: valores.categoria,
            horarios,
            exigeFoto: valores.exigeFoto,
            quantidadeInicial: Number(valores.quantidadeInicial),
            quantidadeMinimaAlerta: Number(valores.quantidadeMinimaAlerta),
            unidade: valores.unidade,
          }),
        );
      }
      this.router.navigateByUrl('/responsavel/medicamentos');
    } catch {
      this.erroEnvio.set('Não foi possível salvar. Confira os horários (ex.: 08:00, 20:00) e os campos obrigatórios.');
    } finally {
      this.salvando.set(false);
    }
  }
}
