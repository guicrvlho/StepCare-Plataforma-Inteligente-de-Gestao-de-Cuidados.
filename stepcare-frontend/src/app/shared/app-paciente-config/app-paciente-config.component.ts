import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { PacienteService } from '../../core/services/paciente.service';
import { CheckinStatus, Paciente } from '../../core/models/paciente.model';

/** Card do detalhe do paciente: login próprio para o App do Paciente e check-in diário. */
@Component({
  selector: 'app-paciente-config',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './app-paciente-config.component.html',
  styleUrl: './app-paciente-config.component.scss',
})
export class AppPacienteConfigComponent implements OnInit {
  private readonly pacienteService = inject(PacienteService);

  readonly paciente = input.required<Paciente>();
  readonly acessoCriado = output<Paciente>();

  readonly email = signal('');
  readonly senha = signal('');
  readonly checkin = signal<CheckinStatus | null>(null);
  readonly horario = signal('09:00');
  readonly erro = signal<string | null>(null);
  readonly mensagem = signal<string | null>(null);

  ngOnInit(): void {
    this.pacienteService.checkin(this.paciente().id).subscribe({
      next: (c) => {
        this.checkin.set(c);
        if (c.horario) {
          this.horario.set(c.horario.slice(0, 5));
        }
      },
      error: () => {},
    });
  }

  async criarAcesso(): Promise<void> {
    this.erro.set(null);
    try {
      const atualizado = await firstValueFrom(
        this.pacienteService.criarAcesso(this.paciente().id, this.email().trim(), this.senha()),
      );
      this.mensagem.set(`Acesso criado. ${this.paciente().nome} entra com ${atualizado.acessoEmail} e a senha definida.`);
      this.senha.set('');
      this.acessoCriado.emit(atualizado);
    } catch (e) {
      this.erro.set((e as { error?: { message?: string } }).error?.message ?? 'Não foi possível criar o acesso.');
    }
  }

  async salvarCheckin(ativo: boolean): Promise<void> {
    this.erro.set(null);
    try {
      this.checkin.set(
        await firstValueFrom(this.pacienteService.configurarCheckin(this.paciente().id, ativo, ativo ? this.horario() : null)),
      );
      this.mensagem.set(ativo ? `Check-in diário ativado às ${this.horario()}.` : 'Check-in diário desativado.');
    } catch (e) {
      this.erro.set((e as { error?: { message?: string } }).error?.message ?? 'Não foi possível salvar o check-in.');
    }
  }
}
