import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { CuidadorService } from '../../core/services/cuidador.service';
import { Usuario } from '../../core/models/usuario.model';
import { ConviteCuidador } from '../../core/models/convite.model';

@Component({
  selector: 'app-cuidadores',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './cuidadores.component.html',
  styleUrl: './cuidadores.component.scss',
})
export class CuidadoresComponent implements OnInit {
  private readonly cuidadorService = inject(CuidadorService);
  private readonly fb = inject(FormBuilder);

  readonly cuidadores = signal<Usuario[]>([]);
  readonly convites = signal<ConviteCuidador[]>([]);
  readonly carregando = signal(true);
  readonly erro = signal<string | null>(null);
  readonly mostrarFormConvite = signal(false);

  readonly formConvite = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
  });

  ngOnInit(): void {
    this.carregar();
  }

  private carregar(): void {
    this.carregando.set(true);
    Promise.all([
      firstValueFrom(this.cuidadorService.listarCuidadoresDaFamilia()),
      firstValueFrom(this.cuidadorService.listarConvites()),
    ])
      .then(([cuidadores, convites]) => {
        this.cuidadores.set(cuidadores);
        this.convites.set(convites);
      })
      .catch(() => this.erro.set('Não foi possível carregar os cuidadores.'))
      .finally(() => this.carregando.set(false));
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
      this.erro.set('Não foi possível enviar o convite.');
    }
  }
}
