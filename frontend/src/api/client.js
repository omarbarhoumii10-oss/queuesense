// Thin wrapper around fetch for the QueueSense API.

export const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '');

export class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.status = status;
  }
}

async function request(path, options = {}) {
  let response;
  try {
    response = await fetch(`${API_URL}${path}`, {
      headers: { 'Content-Type': 'application/json' },
      ...options,
    });
  } catch {
    throw new ApiError(`Can't reach the QueueSense API at ${API_URL}. Is the backend running?`, 0);
  }
  if (!response.ok) {
    // The backend always answers errors with { message, ... }
    const body = await response.json().catch(() => ({}));
    throw new ApiError(body.message || `Request failed (${response.status})`, response.status);
  }
  return response.json();
}

export function getPlaces({ type, search } = {}) {
  const params = new URLSearchParams();
  if (type) params.set('type', type);
  if (search) params.set('search', search);
  const query = params.toString();
  return request(`/api/places${query ? `?${query}` : ''}`);
}

export const getPlace = (id) => request(`/api/places/${id}`);
export const getForecast = (id) => request(`/api/places/${id}/forecast`);
export const getReports = (id) => request(`/api/places/${id}/reports`);
export const getPatterns = (id) => request(`/api/places/${id}/patterns`);

export function postReport(id, occupancyLevel) {
  return request(`/api/places/${id}/reports`, {
    method: 'POST',
    body: JSON.stringify({ occupancyLevel }),
  });
}
