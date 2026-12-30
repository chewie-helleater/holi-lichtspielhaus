import { useMutation, useQueryClient } from '@tanstack/react-query';
import { type ComponentProps, type SubmitEvent, useEffect, useEffectEvent, useState } from 'react';
import { buche, type BuchungAnfrage, gibReservierungFrei } from '../generated';
import { Meldung } from '../Meldung';
import { type Feldfehler, liesAnfrage, pruefe } from '../reservierung/buchungsformular';
import { fehlertyp, istEingabefehler } from '../reservierung/fehlertyp';
import { ladeStand, type Stand } from '../reservierung/ladeStand';
import { useRestzeit } from '../reservierung/useRestzeit';
import { useRueckkehr } from '../reservierung/useRueckkehr';
import { Buchungsuebersicht } from './Buchungsuebersicht';
import type { GewaehlteVorstellung } from './FilmAuswahl';
import type { AktiveReservierung } from './PlatzAuswahl';

const FEHLGESCHLAGEN = 'Das hat nicht geklappt. Bitte versuche es erneut.';
const ANGABEN_ABGELEHNT =
  'Deine Angaben wurden nicht angenommen. Bitte prüfe vor allem E-Mail-Adresse und Telefonnummer.';
const STAND_UNKLAR = 'Die Zeit ist um, und der Stand deiner Buchung ist noch unklar. Bitte versuche es erneut.';

/** Screenreader lesen den Countdown nicht vor, deshalb eine einmalige Warnung. */
const WARNUNG_SEKUNDEN = 60;

type Eigenschaften = {
  vorstellung: GewaehlteVorstellung;
  reservierung: AktiveReservierung;
  onAbgelaufen: () => void;
  onGebucht: () => void;
  /** Neuer Endzeitpunkt, wie ihn der Server nennt. */
  onRestzeit: (endzeitpunkt: number) => void;
  onFreigegeben: () => void;
};

export function Dateneingabe({
  vorstellung,
  reservierung,
  onAbgelaufen,
  onGebucht,
  onRestzeit,
  onFreigegeben,
}: Eigenschaften) {
  const [feldfehler, setFeldfehler] = useState<Feldfehler>({});
  const [hinweis, setHinweis] = useState<string>();
  const buchung = useMutation({
    // Ohne Netz sofort scheitern, statt später unbemerkt zu buchen
    networkMode: 'always',
    mutationFn: (anfrage: BuchungAnfrage) =>
      buche({
        path: { reservierungId: reservierung.reservierungId },
        headers: { 'Reservierung-Token': reservierung.token },
        body: anfrage,
        throwOnError: true,
      }),
    onSuccess: () => onGebucht(),
    onError: (fehler) => {
      switch (fehlertyp(fehler)) {
        // Die Antwort auf einen früheren Versuch ging verloren
        case 'bereits-gebucht':
          return onGebucht();
        case 'reservierung-abgelaufen':
        case 'reservierung-nicht-gefunden':
          return onAbgelaufen();
        default:
          setHinweis(istEingabefehler(fehler) ? ANGABEN_ABGELEHNT : FEHLGESCHLAGEN);
      }
    },
  });
  const freigabe = useMutation({
    networkMode: 'always',
    mutationFn: () =>
      gibReservierungFrei({
        path: { reservierungId: reservierung.reservierungId },
        headers: { 'Reservierung-Token': reservierung.token },
        throwOnError: true,
      }),
    onSuccess: () => onFreigegeben(),
    onError: (fehler) => {
      switch (fehlertyp(fehler)) {
        // Schon gelöscht, damit ist der Platz frei
        case 'reservierung-nicht-gefunden':
          return onFreigegeben();
        case 'bereits-gebucht':
          return onGebucht();
      }
    },
  });
  const sendet = buchung.isPending || freigabe.isPending;
  const restzeit = useRestzeit(reservierung.endzeitpunkt);
  const zeitUm = restzeit === 0;
  const queryClient = useQueryClient();

  function pruefeStand() {
    void ladeStand(reservierung)
      .catch(() => undefined)
      .then(uebernimmStand);
  }

  /** `stand` fehlt, wenn der Server nicht geantwortet hat. */
  function uebernimmStand(stand: Stand | undefined) {
    // Wird inzwischen gesendet, kennt gleich die Antwort darauf den Stand
    if (queryClient.isMutating() > 0) {
      return;
    }
    switch (stand?.name) {
      case 'reserviert':
        return onRestzeit(stand.endzeitpunkt);
      case 'gebucht':
        return onGebucht();
      case 'abgelaufen':
        return onAbgelaufen();
      default:
        // Vorher läuft der Countdown einfach weiter
        if (Date.now() >= reservierung.endzeitpunkt) {
          setHinweis(STAND_UNKLAR);
        }
    }
  }

  useRueckkehr(() => {
    if (!sendet) {
      pruefeStand();
    }
  });

  const behandleAblauf = useEffectEvent(() => {
    // Nach einem Buchungsversuch weiß nur der Server, ob die Plätze gebucht oder verfallen sind
    if (buchung.isIdle) {
      onAbgelaufen();
    } else {
      pruefeStand();
    }
  });
  useEffect(() => {
    // Beim Senden erst die Antwort abwarten
    if (zeitUm && !sendet) {
      behandleAblauf();
    }
  }, [zeitUm, sendet]);

  const minuten = Math.floor(restzeit / 60);
  const sekunden = String(restzeit % 60).padStart(2, '0');

  function sendeAb(ereignis: SubmitEvent<HTMLFormElement>) {
    ereignis.preventDefault();
    const formular = ereignis.currentTarget;
    const anfrage = liesAnfrage(formular);
    const fehler = pruefe(anfrage);
    setFeldfehler(fehler);
    setHinweis(undefined);
    freigabe.reset();
    const [erstes] = Object.keys(fehler);
    if (erstes) {
      formular.querySelector<HTMLInputElement>(`[name=${erstes}]`)?.focus();
    } else {
      buchung.mutate(anfrage);
    }
  }

  return (
    <>
      <h2 tabIndex={-1}>Deine Daten</h2>
      <Buchungsuebersicht vorstellung={vorstellung} plaetze={reservierung.plaetze} />
      <p role="timer" className="restzeit">
        Noch {minuten}:{sekunden} Minuten reserviert
      </p>
      <p role="status">
        {!zeitUm && restzeit <= WARNUNG_SEKUNDEN && 'Deine Reservierung läuft in höchstens einer Minute ab.'}
      </p>
      <button type="button" disabled={sendet} onClick={() => freigabe.mutate()}>
        Anderen Platz wählen
      </button>
      {freigabe.isError && <Meldung text={FEHLGESCHLAGEN} />}
      <form className="formular" noValidate onSubmit={sendeAb}>
        <Eingabe name="name" text="Name" fehler={feldfehler.name} required maxLength={200} autoComplete="name" />
        <Eingabe
          name="geburtsdatum"
          text="Geburtsdatum"
          fehler={feldfehler.geburtsdatum}
          required
          type="date"
          autoComplete="bday"
        />
        <Eingabe
          name="email"
          text="E-Mail-Adresse"
          fehler={feldfehler.email}
          required
          type="email"
          maxLength={254}
          autoComplete="email"
        />
        <Eingabe
          name="telefonnummer"
          text="Telefonnummer (optional)"
          fehler={feldfehler.telefonnummer}
          type="tel"
          maxLength={30}
          autoComplete="tel"
        />
        <Eingabe
          name="agbAkzeptiert"
          text="Ich akzeptiere die AGB"
          fehler={feldfehler.agbAkzeptiert}
          required
          type="checkbox"
        />
        <Eingabe
          name="datenschutzAkzeptiert"
          text="Ich akzeptiere die Datenschutzbestimmungen"
          fehler={feldfehler.datenschutzAkzeptiert}
          required
          type="checkbox"
        />
        <Eingabe name="newsletter" text="Ich möchte den Newsletter erhalten (optional)" type="checkbox" />
        {hinweis && <Meldung text={hinweis} />}
        <button type="submit" className="hauptaktion" disabled={sendet}>
          Verbindlich buchen
        </button>
      </form>
    </>
  );
}

type EingabeEigenschaften = ComponentProps<'input'> & { name: string; text: string; fehler?: string };

function Eingabe({ name, text, fehler, ...attribute }: EingabeEigenschaften) {
  const fehlerId = `${name}-fehler`;
  return (
    <div className={attribute.type === 'checkbox' ? 'feld ankreuzen' : 'feld'}>
      <label htmlFor={name}>{text}</label>
      <input
        id={name}
        name={name}
        aria-invalid={fehler !== undefined}
        aria-describedby={fehler && fehlerId}
        {...attribute}
      />
      {fehler && (
        <p id={fehlerId} className="feldfehler">
          {fehler}
        </p>
      )}
    </div>
  );
}
