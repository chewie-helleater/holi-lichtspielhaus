/** Meldung, die beim Erscheinen in den sichtbaren Bereich gescrollt wird. */
export function Meldung({ text }: { text: string }) {
  return (
    <p key={text} role="alert" className="meldung" ref={scrolleHin}>
      {text}
    </p>
  );
}

function scrolleHin(element: HTMLElement | null) {
  element?.scrollIntoView({ block: 'nearest' });
}
