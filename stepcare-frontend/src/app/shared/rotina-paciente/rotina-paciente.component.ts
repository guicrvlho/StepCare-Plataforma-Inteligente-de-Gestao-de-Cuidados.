import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { ChecklistService } from '../../core/services/checklist.service';
import { ChecklistItem, ROTINA_SUGERIDA } from '../../core/models/checklist.model';

/** Card do detalhe do paciente onde o Responsável define a rotina que o cuidador marca a cada turno. */
@Component({
  selector: 'app-rotina-paciente',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './rotina-paciente.component.html',
  styleUrl: './rotina-paciente.component.scss',
})
export class RotinaPacienteComponent implements OnInit {
  private readonly checklistService = inject(ChecklistService);

  readonly pacienteId = input.required<string>();
  readonly podeEditar = input(false);

  readonly itens = signal<ChecklistItem[]>([]);
  readonly novoItem = signal('');
  readonly erro = signal<string | null>(null);
  readonly salvando = signal(false);

  ngOnInit(): void {
    this.carregar();
  }

  private carregar(): void {
    this.checklistService.listarItens(this.pacienteId()).subscribe({
      next: (itens) => this.itens.set(itens),
      error: () => this.erro.set('Não foi possível carregar a rotina.'),
    });
  }

  async adicionar(descricao = this.novoItem()): Promise<void> {
    if (!descricao.trim()) {
      return;
    }
    this.erro.set(null);
    try {
      const item = await firstValueFrom(this.checklistService.criarItem(this.pacienteId(), descricao));
      this.itens.update((lista) => [...lista, item]);
      this.novoItem.set('');
    } catch {
      this.erro.set('Não foi possível adicionar o item.');
    }
  }

  async usarSugerida(): Promise<void> {
    this.salvando.set(true);
    for (const descricao of ROTINA_SUGERIDA) {
      await this.adicionar(descricao);
    }
    this.salvando.set(false);
  }

  async remover(item: ChecklistItem): Promise<void> {
    try {
      await firstValueFrom(this.checklistService.removerItem(item.id));
      this.itens.update((lista) => lista.filter((i) => i.id !== item.id));
    } catch {
      this.erro.set('Não foi possível remover o item.');
    }
  }
}
