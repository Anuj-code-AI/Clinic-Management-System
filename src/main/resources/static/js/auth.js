(() => {
  const ROLE_ROUTES = {
    DOCTOR: "/doctor",
    STAFF: "/staff",
    ADMIN: "/admin",
  };

  async function fetchCurrentUser() {
    return window.ClinicApi.get("/api/v1/auth/me", { auth: true });
  }

  async function initPortalAuth({ expectedRole, onAuthenticated, onUnauthenticated, onRoleMismatch }) {
    const refreshed = await window.ClinicApi.refreshAccessToken();
    if (!refreshed) {
      onUnauthenticated();
      return;
    }

    try {
      const user = await fetchCurrentUser();
      if (!user || user.role !== expectedRole) {
        window.ClinicApi.clearAccessToken();
        onRoleMismatch(user, expectedRole);
        return;
      }
      onAuthenticated(user);
    } catch {
      window.ClinicApi.clearAccessToken();
      onUnauthenticated();
    }
  }

  async function login({ username, password, expectedRole }) {
    const authData = await window.ClinicApi.post(
      "/api/v1/auth/login",
      { username, password },
      { auth: false, credentials: "include" }
    );

    if (!authData || !authData.accessToken) {
      throw new window.ClinicApi.ApiError("Login did not return an access token.");
    }

    window.ClinicApi.setAccessToken(authData.accessToken);

    const user = await fetchCurrentUser();
    if (!user || user.role !== expectedRole) {
      window.ClinicApi.clearAccessToken();
      try {
        await window.ClinicApi.post("/api/v1/auth/logout", null, {
          auth: false,
          credentials: "include",
        });
      } catch {
        // Ignore logout cleanup failure on role mismatch
      }
      return {
        ok: false,
        roleMismatch: true,
        actualRole: user?.role || authData.role || "UNKNOWN",
      };
    }

    return { ok: true, user };
  }

  async function logout() {
    try {
      await window.ClinicApi.post("/api/v1/auth/logout", null, {
        auth: false,
        credentials: "include",
      });
    } catch {
      // Clear local state even if server logout call fails
    } finally {
      window.ClinicApi.clearAccessToken();
    }
  }

  function getPortalUrlForRole(role) {
    return ROLE_ROUTES[role] || "/";
  }

  window.ClinicAuth = {
    initPortalAuth,
    login,
    logout,
    fetchCurrentUser,
    getPortalUrlForRole,
  };
})();
