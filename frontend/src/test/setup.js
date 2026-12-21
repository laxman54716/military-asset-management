import '@testing-library/jest-dom';

if (typeof window !== 'undefined' && (!window.localStorage || typeof window.localStorage.getItem !== 'function')) {
  const store = {};
  const mockStorage = {
    getItem: (key) => (key in store ? store[key] : null),
    setItem: (key, val) => { store[key] = String(val); },
    removeItem: (key) => { delete store[key]; },
    clear: () => { Object.keys(store).forEach((k) => delete store[k]); },
  };
  Object.defineProperty(window, 'localStorage', { value: mockStorage, writable: true });
  Object.defineProperty(globalThis, 'localStorage', { value: mockStorage, writable: true });
}
