/** App-wide currency display (INR). */
export const CURRENCY_SYMBOL = '₹';

export function formatCurrency(amount) {
  const n = Number(amount);
  if (Number.isNaN(n)) {
    return `${CURRENCY_SYMBOL}0.00`;
  }
  return `${CURRENCY_SYMBOL}${n.toFixed(2)}`;
}
