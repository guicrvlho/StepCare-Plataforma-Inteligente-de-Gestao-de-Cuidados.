export function calcularIdade(dataNascimentoIso: string): number {
  const nascimento = new Date(dataNascimentoIso);
  const hoje = new Date();
  let idade = hoje.getFullYear() - nascimento.getFullYear();
  const aindaNaoFezAniversario =
    hoje.getMonth() < nascimento.getMonth() ||
    (hoje.getMonth() === nascimento.getMonth() && hoje.getDate() < nascimento.getDate());
  if (aindaNaoFezAniversario) {
    idade--;
  }
  return idade;
}

/** Data de calendário aaaa-mm-dd para dd/mm/aaaa, sem passar por Date (que voltaria um dia pelo fuso). */
export function formatarDataCurta(dataIso: string): string {
  const [ano, mes, dia] = dataIso.split('-');
  return `${dia}/${mes}/${ano}`;
}

export function horaCurta(iso: string): string {
  return new Date(iso).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });
}

export function formatarDataHora(iso: string): string {
  const data = new Date(iso);
  const hora = horaCurta(iso);
  const hoje = new Date();
  if (data.toDateString() === hoje.toDateString()) {
    return `Hoje, ${hora}`;
  }
  const ontem = new Date(hoje);
  ontem.setDate(hoje.getDate() - 1);
  if (data.toDateString() === ontem.toDateString()) {
    return `Ontem, ${hora}`;
  }
  return `${data.toLocaleDateString('pt-BR', { day: '2-digit', month: 'short' })}, ${hora}`;
}
