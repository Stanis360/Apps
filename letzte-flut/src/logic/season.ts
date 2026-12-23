/** Um Weihnachten herum ist die Insel geschmückt. main.ts stellt das beim Start ein, Tests bleiben unabhängig vom Datum. */
export const season = { festive: false };
export const isFestive = (d: Date) => d.getMonth() === 11 && d.getDate() >= 20 && d.getDate() <= 27;
