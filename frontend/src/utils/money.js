export function money(value) {
  return `¥${Number(value || 0).toFixed(2)}`;
}

export function moneyFen(fen) {
  return `¥${(Number(fen || 0) / 100).toFixed(2)}`;
}
