/**
 * Returns today's date formatted as YYYY-MM-DD for HTML date inputs and API payloads.
 */
export function todayIsoDate() {
  return new Date().toISOString().split('T')[0];
}

/**
 * Extracts a readable error message from an Axios error response.
 */
export function getApiErrorMessage(err, fallback) {
  return err?.response?.data?.message || fallback;
}
