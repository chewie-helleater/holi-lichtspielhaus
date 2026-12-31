import { useEffect, useEffectEvent } from 'react';

/** Ruft `onRueckkehr` auf, sobald die Seite wieder im Vordergrund ist. */
export function useRueckkehr(onRueckkehr: () => void): void {
  const melde = useEffectEvent(onRueckkehr);

  useEffect(() => {
    function pruefe() {
      if (document.visibilityState === 'visible') {
        melde();
      }
    }
    document.addEventListener('visibilitychange', pruefe);
    return () => document.removeEventListener('visibilitychange', pruefe);
  }, []);
}
