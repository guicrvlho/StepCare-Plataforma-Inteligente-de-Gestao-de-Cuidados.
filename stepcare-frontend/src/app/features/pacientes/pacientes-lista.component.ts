import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { PacienteService } from '../../core/services/paciente.service';
import { Paciente } from '../../core/models/paciente.model';

@Component({
  selector: 'app-pacientes-lista',
  standalone: true,
  imports: [RouterLink, ReactiveFormsModule],
  templateUrl: './pacientes-lista.component.html',
  styleUrl: './pacientes-lista.component.scss',
})
export class PacientesListaComponent implements OnInit {
  private readonly pacienteService = inject(PacienteService);
  private readonly fb = inject(FormBuilder);

  readonly pacientes = signal<Paciente[]>([]);
  readonly carregando = signal(true);
  readonly erro = signal<string | null>(null);
  readonly mostrarFormulario = signal(false);

  readonly form = this.fb.nonNullable.group({
    nome: ['', Validators.required],
    dataNascimento: ['', Validators.required],
    moduloAtivo: ['IDOSO' as 'IDOSO' | 'TEA' | 'AMBOS', Validators.required],
    contatoEmergencia: [''],
    alergias: [''],
    fobias: [''],
    medicoResponsavel: [''],
  });

  ngOnInit(): void {
    this.carregar();
  }

  private carregar(): void {
    this.carregando.set(true);
    this.pacienteService.listar().subscribe({
      next: (pacientes) => {
        this.pacientes.set(pacientes);
        this.carregando.set(false);
      },
      error: () => {
        this.erro.set('Não foi possível carregar os pacientes.');
        this.carregando.set(false);
      },
    });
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
