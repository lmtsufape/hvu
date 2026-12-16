import { useEffect, useState } from "react";
import { getCurrentUsuario } from "../../../../services/userService";

function normalizeRoles(rawRoles) {
  if (!Array.isArray(rawRoles)) {
    return [];
  }
  return rawRoles.map((role) =>
    String(role || "")
      .replace(/^ROLE_/i, "")
      .trim()
      .toLowerCase()
  );
}

export function useSfarAuth(allowedRoles = ["farmaceutico", "medico"]) {
  const [loading, setLoading] = useState(true);
  const [authenticated, setAuthenticated] = useState(false);
  const [authorized, setAuthorized] = useState(false);
  const [roles, setRoles] = useState([]);
  const [usuario, setUsuario] = useState(null);

  const normalizedAllowed = allowedRoles.map((r) => String(r).toLowerCase());
  const allowedKey = normalizedAllowed.join(",");

  useEffect(() => {
    let active = true;

    async function loadAuth() {
      if (typeof window === "undefined") {
        return;
      }

      const token = localStorage.getItem("token");
      if (!token) {
        if (active) {
          setAuthenticated(false);
          setAuthorized(false);
          setRoles([]);
          setUsuario(null);
          setLoading(false);
        }
        return;
      }

      setAuthenticated(true);

      let storedRoles = [];
      try {
        storedRoles = normalizeRoles(JSON.parse(localStorage.getItem("roles") || "[]"));
      } catch {
        storedRoles = [];
      }

      try {
        const userData = await getCurrentUsuario();
        const apiRoles = normalizeRoles(userData?.roles);
        const effectiveRoles = apiRoles.length > 0 ? apiRoles : storedRoles;
        const allowedList = allowedKey ? allowedKey.split(",") : [];
        const hasAccess = allowedList.some((r) => effectiveRoles.includes(r));

        if (active) {
          setRoles(effectiveRoles);
          setUsuario(userData?.usuario || null);
          setAuthorized(hasAccess);
        }
      } catch (error) {
        if (error?.response?.status === 401) {
          try {
            localStorage.removeItem("token");
            localStorage.removeItem("roles");
            localStorage.removeItem("sfar_somente_farmacia");
          } catch {
            // Ignora erro de storage
          }
          if (active) {
            setAuthenticated(false);
            setAuthorized(false);
            setRoles([]);
            setUsuario(null);
          }
          return;
        }
        const allowedList = allowedKey ? allowedKey.split(",") : [];
        const hasAccess = allowedList.some((r) => storedRoles.includes(r));
        if (active) {
          setRoles(storedRoles);
          setUsuario(null);
          setAuthorized(hasAccess);
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    loadAuth();
    return () => {
      active = false;
    };
  }, [allowedKey]);

  return {
    loading,
    authenticated,
    authorized,
    roles,
    usuario,
    isFarmaceutico: roles.includes("farmaceutico"),
    isMedico: roles.includes("medico"),
  };
}
