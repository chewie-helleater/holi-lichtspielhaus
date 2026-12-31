/** Meldung für eine fehlgeschlagene Abfrage mit der Möglichkeit, sie zu wiederholen. */
export function Ladefehler({ text, onErneut }: { text: string; onErneut: () => void }) {
  return (
    <div role="alert">
      <p>{text}</p>
      <button type="button" onClick={onErneut}>
        Erneut versuchen
      </button>
    </div>
  );
}
