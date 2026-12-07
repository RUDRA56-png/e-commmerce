import { useEffect, useState, useCallback } from 'react';
/** Runs an async loader on mount/deps change. Returns {data, loading, error, reload}. */
export default function useAsync(fn, deps = []) {
  const [state, set] = useState({ data: null, loading: true, error: null });
  const run = useCallback(() => {
    set((s) => ({ ...s, loading: true, error: null }));
    return fn().then((data) => set({ data, loading: false, error: null }))
      .catch((e) => set({ data: null, loading: false, error: e.response?.data?.message || e.message }));
  }, deps); // eslint-disable-line
  useEffect(() => { run(); }, [run]);
  return { ...state, reload: run, setData: (data) => set((s) => ({ ...s, data })) };
}
