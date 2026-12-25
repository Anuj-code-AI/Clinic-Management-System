(() => {
  const DEFAULT_STREAM_URL = "/api/v1/events/stream";
  const MAX_SEEN_IDS = 200;
  const BACKOFF_DELAYS_MS = [2000, 4000, 8000, 15000, 30000];

  function createClinicSseClient({ onEvent, onStatusChange } = {}) {
    let abortController = null;
    let reconnectTimer = null;
    let active = false;
    let attempt = 0;
    let lastStatus = "offline";
    const seenIds = new Set();
    const seenOrder = [];

    function setStatus(state, label) {
      lastStatus = state;
      if (typeof onStatusChange === "function") {
        onStatusChange(state, label);
      }
    }

    function rememberEventId(id) {
      if (!id) return false;
      if (seenIds.has(id)) return true;
      seenIds.add(id);
      seenOrder.push(id);
      if (seenOrder.length > MAX_SEEN_IDS) {
        const oldest = seenOrder.shift();
        seenIds.delete(oldest);
      }
      return false;
    }

    function clearReconnectTimer() {
      if (reconnectTimer) {
        window.clearTimeout(reconnectTimer);
        reconnectTimer = null;
      }
    }

    function scheduleReconnect() {
      if (!active) return;
      clearReconnectTimer();
      const delay = BACKOFF_DELAYS_MS[Math.min(attempt, BACKOFF_DELAYS_MS.length - 1)];
      attempt += 1;
      setStatus("reconnecting", "Reconnecting");
      reconnectTimer = window.setTimeout(() => {
        if (active) {
          connect();
        }
      }, delay);
    }

    function dispatchParsedEvent(rawEventName, rawId, dataLines) {
      if (!active) return;
      const eventId = rawId ? rawId.trim() : "";
      if (eventId && rememberEventId(eventId)) {
        return;
      }
      const dataStr = dataLines.join("\n");
      let payload = dataStr;
      if (dataStr && (dataStr.startsWith("{") || dataStr.startsWith("["))) {
        try {
          payload = JSON.parse(dataStr);
        } catch {
          payload = dataStr;
        }
      }
      const eventType = (rawEventName && rawEventName.trim()) || (payload && payload.type) || "message";
      if (typeof onEvent === "function") {
        onEvent({ type: eventType, id: eventId || null, data: payload });
      }
    }

    async function readSseStream(body) {
      const reader = body.getReader();
      const decoder = new TextDecoder("utf-8");
      let buffer = "";
      let eventName = "";
      let eventId = "";
      let dataLines = [];

      while (active) {
        const { value, done } = await reader.read();
        if (done) break;
        buffer += decoder.decode(value, { stream: true });

        let newlineIndex;
        while ((newlineIndex = buffer.indexOf("\n")) !== -1) {
          let line = buffer.slice(0, newlineIndex);
          buffer = buffer.slice(newlineIndex + 1);
          if (line.endsWith("\r")) {
            line = line.slice(0, -1);
          }

          if (line === "") {
            if (dataLines.length > 0 || eventName) {
              dispatchParsedEvent(eventName, eventId, dataLines);
            }
            eventName = "";
            eventId = "";
            dataLines = [];
            continue;
          }

          if (line.startsWith(":")) {
            continue; // Heartbeat comment
          }

          const colonIdx = line.indexOf(":");
          const field = colonIdx === -1 ? line : line.slice(0, colonIdx);
          let val = colonIdx === -1 ? "" : line.slice(colonIdx + 1);
          if (val.startsWith(" ")) val = val.slice(1);

          if (field === "event") {
            eventName = val;
          } else if (field === "id") {
            eventId = val;
          } else if (field === "data") {
            dataLines.push(val);
          }
        }
      }
    }

    async function connect({ retriedAuth = false } = {}) {
      if (!active) return;
      clearReconnectTimer();

      const api = window.ClinicApi;
      let token = api && typeof api.getAccessToken === "function" ? api.getAccessToken() : null;
      if (!token && api && typeof api.refreshAccessToken === "function") {
        const refreshed = await api.refreshAccessToken();
        token = refreshed?.accessToken || api.getAccessToken();
      }
      if (!token) {
        setStatus("offline", "Offline");
        scheduleReconnect();
        return;
      }

      abortController = new AbortController();
      try {
        const response = await fetch(DEFAULT_STREAM_URL, {
          method: "GET",
          headers: {
            Accept: "text/event-stream",
            Authorization: `Bearer ${token}`,
          },
          credentials: "same-origin",
          cache: "no-store",
          signal: abortController.signal,
        });

        if (response.status === 401 && !retriedAuth && api?.refreshAccessToken) {
          const refreshed = await api.refreshAccessToken();
          if (refreshed?.accessToken && active) {
            return connect({ retriedAuth: true });
          }
          setStatus("offline", "Offline");
          return;
        }

        if (!response.ok || !response.body) {
          setStatus("offline", "Offline");
          if (response.status !== 403) {
            scheduleReconnect();
          }
          return;
        }

        attempt = 0;
        setStatus("live", "Live");
        await readSseStream(response.body);
        if (active) {
          scheduleReconnect();
        }
      } catch (err) {
        if (!active || err?.name === "AbortError") {
          return;
        }
        setStatus("reconnecting", "Reconnecting");
        scheduleReconnect();
      }
    }

    function start() {
      if (active) return;
      active = true;
      attempt = 0;
      setStatus("reconnecting", "Connecting");
      connect();
    }

    function stop() {
      active = false;
      clearReconnectTimer();
      if (abortController) {
        abortController.abort();
        abortController = null;
      }
      setStatus("offline", "Offline");
    }

    function isLive() {
      return lastStatus === "live";
    }

    return {
      start,
      stop,
      isLive,
    };
  }

  window.ClinicSse = {
    createClinicSseClient,
  };
})();
