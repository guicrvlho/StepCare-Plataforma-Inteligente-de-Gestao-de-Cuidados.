import { FormGroup } from '@angular/forms';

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
  const curto = controles.find(([, c]) => c.hasError('minlength'));
  if (curto) {
    const minimo = curto[1].getError('minlength').requiredLength;
    return curto[0] === 'senha'
      ? `A senha precisa ter pelo menos ${minimo} caracteres.`
      : `Um dos campos precisa ter pelo menos ${minimo} caracteres.`;
  }
  return 'Confira os campos do formulário.';
}
