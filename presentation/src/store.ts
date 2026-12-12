import { useSyncExternalStore } from 'react';

// Tiny shared store so the 3D canvas and the HTML panels can talk to each other.
type State = { umlSelected: string; blackoutStep: number };

let state: State = { umlSelected: 'Appliance', blackoutStep: 0 };
const listeners = new Set<() => void>();

export function setStore(patch: Partial<State>) {
  const next = { ...state, ...patch };
  if (next.umlSelected === state.umlSelected && next.blackoutStep === state.blackoutStep) return;
  state = next;
  listeners.forEach((l) => l());
}

export function useStore<T>(pick: (s: State) => T): T {
  return useSyncExternalStore(
    (l) => {
      listeners.add(l);
      return () => listeners.delete(l);
    },
    () => pick(state),
  );
}
