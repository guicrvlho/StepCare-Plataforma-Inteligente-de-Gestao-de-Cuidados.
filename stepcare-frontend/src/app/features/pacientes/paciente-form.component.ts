import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { PacienteService } from '../../core/services/paciente.service';
import { Paciente } from '../../core/models/paciente.model';
import { hojeIso, motivoFormularioInvalido, naoFutura } from '../../core/utils/form.util';

@Component({
  selector: 'app-paciente-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './paciente-form.component.html',
  styleUrl: './paciente-form.component.scss',
})
export class PacienteFormComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly pacienteService = inject(PacienteService);
  private readonly fb = inject(FormBuilder);

  private pacienteId: string | null = null;

  protected readonly modo = signal<'criar' | 'editar'>('criar');
  protected readonly carregando = signal(false);
  protected readonly salvando = signal(false);
  protected readonly erro = signal<string | null>(null);
  /** Erro do botão Salvar: exibido junto às ações para ficar visível ao lado de quem clicou. */
  protected readonly erroEnvio = signal<string | null>(null);
  protected readonly hoje = hojeIso();

  protected readonly titulo = computed(() => (this.modo() === 'editar' ? 'Editar paciente' : 'Novo paciente'));

  readonly form = this.fb.nonNullable.group({
    nome: ['', Validators.required],
    dataNascimento: ['', [Validators.required, naoFutura]],
    moduloAtivo: ['IDOSO' as Paciente['moduloAtivo'], Validators.required],
    contatoEmergencia: [''],
    alergias: [''],
    fobias: [''],
    medicoResponsavel: [''],
  });

  ngOnInit(): void {
    this.pacienteId = this.route.snapshot.paramMap.get('id');
    if (this.pacienteId) {
      this.modo.set('editar');
      this.carregarPaciente(this.pacienteId);
    }
  }

  private carregarPaciente(id: string): void {
    this.carregando.set(true);
    this.pacienteService.buscar(id).subscribe({
      next: (p) => {
        this.form.patchValue({
          nome: p.nome,
          dataNascimento: p.dataNascimento,
          moduloAtivo: p.moduloAtivo,
          contatoEmergencia: p.contatoEmergencia ?? '',
          alergias: p.alergias ?? '',
          fobias: p.fobias ?? '',
          medicoResponsavel: p.medicoResponsavel ?? '',
        });
        this.carregando.set(false);
      },
      error: () => {
        this.erro.set('Não foi possível carregar os dados do paciente.');
        this.carregando.set(false);
      },
    });
  }

  protected voltarPara(): string[] {
    return this.pacienteId ? ['/responsavel/pacientes', this.pacienteId] : ['/responsavel/pacientes'];
  }

  async salvar(): Promise<void> {
    if (this.form.invalid) {
      this.erroEnvio.set(motivoFormularioInvalido(this.form));
      return;
    }
    this.erroEnvio.set(null);
    this.salvando.set(true);
    const payload = this.form.getRawValue();

    try {
      if (this.pacienteId) {
        await firstValueFrom(this.pacienteService.atualizar(this.pacienteId, payload));
        this.router.navigate(['/responsavel/pacientes', this.pacienteId]);
      } else {
        const criado = await firstValueFrom(this.pacienteService.criar(payload));
        this.router.navigate(['/responsavel/pacientes', criado.id]);
      }
    } catch {
      this.erroEnvio.set('Não foi possível salvar os dados. Confira os campos obrigatórios.');
    } finally {
      this.salvando.set(false);
    }
  }
}
