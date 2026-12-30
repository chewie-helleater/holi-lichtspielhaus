import { useEffect, useEffectEvent, useState } from 'react';

/**
 * Restzeit in ganzen Sekunden, nie negativ. Ruft `onAbgelaufen` am Ende genau einmal auf.
 *
 * Rechnet jedes Mal neu mit der Uhr, statt herunterzuzählen: Im Hintergrund drosseln oder stoppen Browser den Takt.
 */
export function useRestzeit(endzeitpunkt: number, onAbgelaufen: () => void): number {
  const [jetzt, setJetzt] = useState(() => Date.now());
  const meldeAblauf = useEffectEvent(onAbgelaufen);

  useEffect(() => {
    const takt = setInterval(aktualisiere, 1000);
    document.addEventListener('visibilitychange', aktualisiere);

    function beende() {
      clearInterval(takt);
      document.removeEventListener('visibilitychange', aktualisiere);
    }

    function aktualisiere() {
      const zeit = Date.now();
      setJetzt(zeit);
      if (zeit >= endzeitpunkt) {
        beende();
        meldeAblauf();
      }
    }

    return beende;
  }, [endzeitpunkt]);

  return Math.max(0, Math.ceil((endzeitpunkt - jetzt) / 1000));
}
