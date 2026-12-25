(() => {
  let accessToken = null;
  let refreshPromise = null;
  let authExpiredHandler = null;

  class ApiError extends Error {
    constructor(message, { status = 0, errorCode = null, errors = null, payload = null } = {}) {
      super(message);
      this.name = "ApiError";
      this.status = status;
      this.errorCode = errorCode;
      this.errors = errors;
      this.payload = payload;
    }
  }

  function setAccessToken(token) {
    accessToken = token || null;
  }

  function clearAccessToken() {
    accessToken = null;
  }

  function hasAccessToken() {
    return Boolean(accessToken);
  }

  function getAccessToken() {
    return accessToken;
  }

  function onAuthExpired(handler) {
    authExpiredHandler = typeof handler === "function" ? handler : null;
  }

  async function parseResponseBody(response) {
    const contentType = response.headers.get("content-type") || "";
    const text = await response.text();
    if (!text) return null;
    if (contentType.includes("application/json") || text.trim().startsWith("{") || text.trim().startsWith("[")) {
      try {
        return JSON.parse(text);
      } catch {
        return { rawText: text };
      }
    }
    return { rawText: text };
  }

  function extractErrorMessage(status, payload) {
    if (payload && typeof payload === "object") {
      if (payload.message) return payload.message;
      if (payload.error) return payload.error;
      if (payload.rawText) return payload.rawText.slice(0, 200);
    }
    if (status === 401) return "Your session has expired. Please sign in again.";
    if (status === 403) return "You do not have permission to perform this action.";
    if (status === 404) return "Requested resource was not found.";
    if (status === 409) return "This action conflicts with the current state.";
    if (status === 429) return "Too many requests. Please wait a moment and try again.";
    return `Request failed with status ${status || "network error"}.`;
  }

  async function refreshAccessToken() {
    if (refreshPromise) {
      return refreshPromise;
    }

    refreshPromise = (async () => {
      try {
        const response = await fetch("/api/v1/auth/refresh", {
          method: "POST",
          credentials: "include",
          headers: { Accept: "application/json" },
        });
        const payload = await parseResponseBody(response);
        if (!response.ok || !payload || !payload.success || !payload.data || !payload.data.accessToken) {
          clearAccessToken();
          return null;
        }
        setAccessToken(payload.data.accessToken);
        return payload.data;
      } catch {
        clearAccessToken();
        return null;
      } finally {
        refreshPromise = null;
      }
    })();

    return refreshPromise;
  }

  async function request(path, options = {}) {
    const {
      method = "GET",
      body = undefined,
      headers = {},
      auth = true,
      credentials = "same-origin",
      unwrapEnvelope = true,
      _retried = false,
    } = options;

    const reqHeaders = {
      Accept: "application/json",
      ...headers,
    };

    let reqBody = body;
    if (body !== undefined && body !== null && !(body instanceof FormData)) {
      if (!reqHeaders["Content-Type"]) {
        reqHeaders["Content-Type"] = "application/json";
      }
      reqBody = typeof body === "string" ? body : JSON.stringify(body);
    }

    if (auth && accessToken) {
      reqHeaders["Authorization"] = `Bearer ${accessToken}`;
    }

    let response;
    try {
      response = await fetch(path, {
        method,
        headers: reqHeaders,
        body: reqBody,
        credentials,
      });
    } catch (networkErr) {
      throw new ApiError("Network error. Please check your connection and try again.", {
        status: 0,
        errorCode: "NETWORK_ERROR",
      });
    }

    if (response.status === 401 && auth && !_retried) {
      const refreshed = await refreshAccessToken();
      if (refreshed && accessToken) {
        return request(path, { ...options, _retried: true });
      }
      clearAccessToken();
      if (authExpiredHandler) {
        authExpiredHandler();
      }
      throw new ApiError("Session expired. Please log in again.", {
        status: 401,
        errorCode: "UNAUTHORIZED",
      });
    }

    const payload = await parseResponseBody(response);

    if (response.status === 403) {
      throw new ApiError(extractErrorMessage(403, payload), {
        status: 403,
        errorCode: payload?.errorCode || "FORBIDDEN",
        errors: payload?.errors || null,
        payload,
      });
    }

    if (!response.ok) {
      throw new ApiError(extractErrorMessage(response.status, payload), {
        status: response.status,
        errorCode: payload?.errorCode || null,
        errors: payload?.errors || null,
        payload,
      });
    }

    if (!unwrapEnvelope) {
      return payload;
    }

    if (payload && typeof payload === "object" && Object.prototype.hasOwnProperty.call(payload, "success")) {
      if (!payload.success) {
        throw new ApiError(payload.message || "Request failed.", {
          status: response.status,
          errorCode: payload.errorCode || null,
          errors: payload.errors || null,
          payload,
        });
      }
      return payload.data;
    }

    return payload;
  }

  function get(path, options = {}) {
    return request(path, { ...options, method: "GET" });
  }

  function post(path, body, options = {}) {
    return request(path, { ...options, method: "POST", body });
  }

  function put(path, body, options = {}) {
    return request(path, { ...options, method: "PUT", body });
  }

  function patch(path, body, options = {}) {
    return request(path, { ...options, method: "PATCH", body });
  }

  function del(path, options = {}) {
    return request(path, { ...options, method: "DELETE" });
  }

  function getTodayIST() {
    return window.ClinicTime.getTodayDate();
  }

  function formatDateOnly(isoDate) {
    return window.ClinicTime.formatLocalDate(isoDate);
  }

  function formatDateTimeIST(isoTimestamp) {
    return window.ClinicTime.formatTimestamp(isoTimestamp);
  }

  function formatTimeIST(timeStr) {
    return window.ClinicTime.formatLocalTime(timeStr);
  }

  function escapeHtml(value) {
    if (value === null || value === undefined) return "";
    return String(value)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  window.ClinicApi = {
    ApiError,
    setAccessToken,
    clearAccessToken,
    hasAccessToken,
    getAccessToken,
    onAuthExpired,
    refreshAccessToken,
    request,
    get,
    post,
    put,
    patch,
    del,
    getTodayIST,
    formatDateOnly,
    formatDateTimeIST,
    formatTimeIST,
    escapeHtml,
  };
})();
