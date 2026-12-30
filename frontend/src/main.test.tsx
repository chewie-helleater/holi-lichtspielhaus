import { act, screen } from '@testing-library/react';
import { beforeEach, expect, test, vi } from 'vitest';

vi.mock('./generated', () => ({ ladeFilme: () => new Promise(() => {}) }));

beforeEach(() => {
  vi.resetModules();
  document.body.innerHTML = '';
});

test('zeigt die App im Element #root', async () => {
  document.body.innerHTML = '<div id="root"></div>';
  await act(() => import('./main'));
  expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Holi Lichtspielhaus');
  expect(screen.getByText('Das Programm wird geladen …')).toBeInTheDocument();
});

test('meldet ein fehlendes Element #root', async () => {
  await expect(import('./main')).rejects.toThrow('Element #root fehlt in index.html');
});
