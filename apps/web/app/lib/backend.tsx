import { createContext, useContext, useMemo, type ReactNode } from "react";
import { makeApiClient, type ApiClient } from "./api";

export type Backend = "python";

interface BackendContextValue {
  backend: Backend;
  baseUrl: string;
  api: ApiClient;
}

const BackendContext = createContext<BackendContextValue | null>(null);

export function BackendProvider({ children }: { children: ReactNode }) {
  const value = useMemo<BackendContextValue>(() => {
    const baseUrl = import.meta.env.VITE_PY_API_URL ?? "http://localhost:8000";
    return {
      backend: "python",
      baseUrl,
      api: makeApiClient(baseUrl),
    };
  }, []);

  return (
    <BackendContext.Provider value={value}>{children}</BackendContext.Provider>
  );
}

export function useBackend(): BackendContextValue {
  const ctx = useContext(BackendContext);
  if (!ctx) {
    throw new Error("useBackend must be used inside <BackendProvider>");
  }
  return ctx;
}

export function useApi(): ApiClient {
  return useBackend().api;
}
