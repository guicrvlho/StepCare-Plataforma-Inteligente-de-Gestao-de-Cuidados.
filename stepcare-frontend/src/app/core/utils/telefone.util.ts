export function extrairTelefone(contato: string | null): string | null {
  if (!contato) {
    return null;
  }
  const match = contato.match(/[\d()+\-\s]{8,}/);
  return match ? match[0].trim() : null;
}
