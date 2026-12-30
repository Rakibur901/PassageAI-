import axios, { type AxiosRequestConfig } from "axios";

export const TOKEN_STORAGE_KEY = "PassageAI.token";
export const UNAUTHORIZED_EVENT = "PassageAI:unauthorized";
export const BACKEND_WAKING_EVENT = "PassageAI:backend-waking";
export const BACKEND_READY_EVENT = "PassageAI:backend-ready";

const MAX_COLD_START_RETRIES = 3;
const RETRY_BASE_DELAY_MS = 2_000;
const WAKING_NOTICE_DELAY_MS = 3_500;
const RETRYABLE_STATUS_CODES = new Set([502, 503, 504]);

interface RetryableConfig extends AxiosRequestConfig {
  __retryCount?: number;
  __wakeTimer?: number;
  __countedWaking?: boolean;
}

let inFlightSlowRequests = 0;

function markConfigWaking(config: RetryableConfig) {
  if (!config.__countedWaking) {
    config.__countedWaking = true;
    inFlightSlowRequests += 1;
    if (inFlightSlowRequests === 1) {
      window.dispatchEvent(new Event(BACKEND_WAKING_EVENT));
    }
  }
}

function clearWakingTimer(config: RetryableConfig | undefined) {
  if (!config) {
    return;
  }
  if (config.__wakeTimer !== undefined) {
    window.clearTimeout(config.__wakeTimer);
    config.__wakeTimer = undefined;
  }
}

function settleConfigWaking(config: RetryableConfig | undefined) {
  clearWakingTimer(config);
  if (config?.__countedWaking) {
    config.__countedWaking = false;
    if (inFlightSlowRequests > 0) {
      inFlightSlowRequests -= 1;
    }
    if (inFlightSlowRequests === 0) {
      window.dispatchEvent(new Event(BACKEND_READY_EVENT));
    }
  }
}

function isRetryableSafeRequest(error: unknown): boolean {
  if (!axios.isAxiosError(error) || !error.config) {
    return false;
  }
  const method = (error.config.method ?? "get").toLowerCase();
  if (method !== "get" && method !== "head") {
    return false;
  }
  if (error.code === "ERR_CANCELED") {
    return false;
  }
  if (!error.response) {
    // Network error or timeout — commonly seen while a free-tier server wakes up.
    return true;
  }
  return RETRYABLE_STATUS_CODES.has(error.response.status);
}

function sleep(ms: number): Promise<void> {
  return new Promise((resolve) => window.setTimeout(resolve, ms));
}

const baseURL = (
  import.meta.env.VITE_API_URL ?? "http://localhost:8080/api"
).replace(/\/+$/, "");

export const api = axios.create({
  baseURL,
  timeout: 30_000,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_STORAGE_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  const retryConfig = config as RetryableConfig;
  if (retryConfig.__wakeTimer === undefined && !retryConfig.__countedWaking) {
    retryConfig.__wakeTimer = window.setTimeout(() => {
      retryConfig.__wakeTimer = undefined;
      markConfigWaking(retryConfig);
    }, WAKING_NOTICE_DELAY_MS);
  }

  return config;
});

api.interceptors.response.use(
  (response) => {
    settleConfigWaking(response.config as RetryableConfig);
    return response;
  },
  async (error: unknown) => {
    if (axios.isAxiosError(error)) {
      const config = error.config as RetryableConfig | undefined;
      clearWakingTimer(config);

      if (error.response?.status === 401) {
        settleConfigWaking(config);
        localStorage.removeItem(TOKEN_STORAGE_KEY);
        window.dispatchEvent(new Event(UNAUTHORIZED_EVENT));
        return Promise.reject(error);
      }

      const retryCount = config?.__retryCount ?? 0;
      if (config && isRetryableSafeRequest(error) && retryCount < MAX_COLD_START_RETRIES) {
        config.__retryCount = retryCount + 1;
        markConfigWaking(config);
        const delayMs = RETRY_BASE_DELAY_MS * 2 ** retryCount;
        await sleep(delayMs);
        return api.request(config);
      }

      settleConfigWaking(config);
    }

    return Promise.reject(error);
  },
);
