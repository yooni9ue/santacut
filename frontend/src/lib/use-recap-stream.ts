"use client";

import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { isRecapSettled, watchRecap } from "./results";

/**
 * Keeps the ["me", "recap"] cache fed from the recap stream: the current recap on connect, then each card or report update as it lands.
 * Returns true while the stream is live; false once the recap is settled or the stream drops, so the caller's polling takes over.
 */
export function useRecapStream(enabled: boolean) {
  const client = useQueryClient();
  const [live, setLive] = useState(true);
  useEffect(() => {
    if (!enabled) return;
    return watchRecap(recap => {
      client.setQueryData(["me", "recap"], recap);
      if (isRecapSettled(recap)) setLive(false);
    }, () => setLive(false));
  }, [enabled, client]);
  return enabled && live;
}
