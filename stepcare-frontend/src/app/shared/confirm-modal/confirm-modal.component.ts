import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-confirm-modal',
  standalone: true,
  templateUrl: './confirm-modal.component.html',
  styleUrl: './confirm-modal.component.scss',
})
export class ConfirmModalComponent {
  @Input() aberto = false;
  @Input() titulo = 'Confirmar exclusão';
  @Input() mensagem = 'Esta ação não pode ser desfeita. Deseja continuar?';
  @Input() textoConfirmar = 'Excluir';
  @Input() textoCancelar = 'Cancelar';

  @Output() confirmar = new EventEmitter<void>();
  @Output() cancelar = new EventEmitter<void>();

  protected fecharAoClicarFora(evento: MouseEvent): void {
    if (evento.target === evento.currentTarget) {
      this.cancelar.emit();
    }
  }
}
