import { useQuery } from '@tanstack/react-query';
import { useEffect, useEffectEvent } from 'react';
import { Ladefehler } from '../Ladefehler';
import { ladeStand, type Stand } from '../reservierung/ladeStand';
import type { Zugriff } from '../reservierung/speicher';

type Eigenschaften = {
  zugriff: Zugriff;
  onStand: (stand: Stand) => void;
  onNeueBuchung: () => void;
};

/** Lädt nach dem Neuladen der Seite den Stand der gemerkten Reservierung. */
export function Fortsetzen({ zugriff, onStand, onNeueBuchung }: Eigenschaften) {
  const { data: stand, isError, refetch } = useQuery({
    queryKey: ['reservierung', zugriff.reservierungId],
    queryFn: () => ladeStand(zugriff),
    // Ein alter Stand darf nie wieder auftauchen
    gcTime: 0,
  });
  const melde = useEffectEvent(onStand);

  useEffect(() => {
    if (stand) {
      melde(stand);
    }
  }, [stand]);

  return isError ? (
    <>
      <Ladefehler text="Deine Reservierung konnte nicht geladen werden." onErneut={() => refetch()} />
      <button type="button" onClick={onNeueBuchung}>
        Neue Buchung
      </button>
    </>
  ) : (
    <p role="status">Deine Reservierung wird geladen …</p>
  );
}
