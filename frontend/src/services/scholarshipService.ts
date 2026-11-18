import type {
  PagedResponse,
  Scholarship,
  ScholarshipFilters,
} from "../types/scholarship";

const BASE = "/api/v1";

/** Build query string from an object, omitting empty values. */
function qs(params: Record<string, string | number | undefined>): string {
  const parts = Object.entries(params)
    .filter(([, v]) => v !== undefined && v !== "" && v !== null)
    .map(([k, v]) => `${encodeURIComponent(k)}=${encodeURIComponent(String(v))}`);
  return parts.length ? "?" + parts.join("&") : "";
}

/** Basic auth header for authenticated requests (dev convenience). */
function authHeader(email: string, password: string): HeadersInit {
  return {
    Authorization: "Basic " + btoa(`${email}:${password}`),
    "Content-Type": "application/json",
  };
}

async function request<T>(url: string, options?: RequestInit): Promise<T> {
  const res = await fetch(url, { credentials: "include", ...options });
  if (!res.ok) {
    const body = await res.json().catch(() => ({})) as { message?: string };
    throw new Error(body.message ?? `HTTP ${res.status}`);
  }
  // 204 No Content
  if (res.status === 204) return undefined as unknown as T;
  return res.json() as Promise<T>;
}

// ----------------------------------------------------------------
// Public API — no auth required
// ----------------------------------------------------------------

export async function listScholarships(
  filters: ScholarshipFilters = {},
  page = 0,
  size = 12,
): Promise<PagedResponse<Scholarship>> {
  const query = qs({
    country:     filters.country,
    level:       filters.level,
    fundingType: filters.fundingType,
    search:      filters.search,
    page,
    size,
  });
  return request<PagedResponse<Scholarship>>(`${BASE}/scholarships${query}`);
}

export async function getScholarship(id: string): Promise<Scholarship> {
  return request<Scholarship>(`${BASE}/scholarships/${id}`);
}

export async function compareScholarships(ids: string[]): Promise<Scholarship[]> {
  const query = "?" + ids.map((id) => `ids=${encodeURIComponent(id)}`).join("&");
  return request<Scholarship[]>(`${BASE}/scholarships/compare${query}`);
}

// ----------------------------------------------------------------
// Authenticated API — saved scholarships
// Using the dev admin credentials stored in sessionStorage.
// In a real app this would be replaced by a proper auth context/JWT.
// ----------------------------------------------------------------

function getStoredCreds(): { email: string; password: string } | null {
  const raw = sessionStorage.getItem("passageai_creds");
  if (!raw) return null;
  try {
    return JSON.parse(raw) as { email: string; password: string };
  } catch {
    return null;
  }
}

export function storeCreds(email: string, password: string): void {
  sessionStorage.setItem("passageai_creds", JSON.stringify({ email, password }));
}

export function clearCreds(): void {
  sessionStorage.removeItem("passageai_creds");
}

export function isLoggedIn(): boolean {
  return getStoredCreds() !== null;
}

export async function listSavedScholarships(): Promise<Scholarship[]> {
  const creds = getStoredCreds();
  if (!creds) throw new Error("Not authenticated");
  return request<Scholarship[]>(`${BASE}/me/saved-scholarships`, {
    headers: authHeader(creds.email, creds.password),
  });
}

export async function saveScholarship(id: string): Promise<void> {
  const creds = getStoredCreds();
  if (!creds) throw new Error("Not authenticated");
  return request<void>(`${BASE}/me/saved-scholarships/${id}`, {
    method: "POST",
    headers: authHeader(creds.email, creds.password),
  });
}

export async function unsaveScholarship(id: string): Promise<void> {
  const creds = getStoredCreds();
  if (!creds) throw new Error("Not authenticated");
  return request<void>(`${BASE}/me/saved-scholarships/${id}`, {
    method: "DELETE",
    headers: authHeader(creds.email, creds.password),
  });
}
