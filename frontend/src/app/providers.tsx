"use client";

import { QueryClientProvider } from "@tanstack/react-query";
import { useEffect } from "react";
import { getQueryClient } from "@/lib/query-client";
import { getAdsCohort } from "@/lib/adsense";

export default function Providers({ children }: { children: React.ReactNode }) {
  useEffect(() => { getAdsCohort(); }, []);
  return (
    <QueryClientProvider client={getQueryClient()}>
      {children}
    </QueryClientProvider>
  );
}
