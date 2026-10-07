import { AbstractControl, FormGroup, ValidationErrors } from '@angular/forms';

/** Hoje como aaaa-mm-dd (data local), no mesmo formato de um <input type="date">. */
export function hojeIso(): string {
  const d = new Date();
  const mes = String(d.getMonth() + 1).padStart(2, '0');
  const dia = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${mes}-${dia}`;
}

/** Validador para datas de calendário que não podem estar no futuro (ex.: nascimento). */
export function naoFutura(control: AbstractControl): ValidationErrors | null {
  const valor = control.value as string;
  return valor && valor > hojeIso() ? { dataFutura: true } : null;
}

/** Marca o formulário como tocado e explica, em uma frase, por que o envio foi bloqueado. */
export function motivoFormularioInvalido(form: FormGroup): string {
  form.markAllAsTouched();
  const controles = Object.entries(form.controls);

  if (controles.some(([, c]) => c.hasError('required'))) {
    return 'Preencha todos os campos obrigatórios.';
  }
  if (controles.some(([, c]) => c.hasError('email'))) {
    return 'Informe um e-mail válido.';
  }
  if (controles.some(([, c]) => c.hasError('dataFutura'))) {
    return 'A data de nascimento não pode estar no futuro.';
  }
  const curto = controles.find(([, c]) => c.hasError('minlength'));
  if (curto) {
    const minimo = curto[1].getError('minlength').requiredLength;
    return curto[0] === 'senha'
      ? `A senha precisa ter pelo menos ${minimo} caracteres.`
      : `Um dos campos precisa ter pelo menos ${minimo} caracteres.`;
  }
  return 'Confira os campos do formulário.';
}
