import axios from "axios";

// When VITE_API_BASE_URL is empty we use relative URLs, which the Vite dev
// server proxies to the backend (see vite.config.js). In production set this
// to the deployed backend origin.
const baseURL = import.meta.env.VITE_API_BASE_URL || "";

const client = axios.create({
  baseURL,
  timeout: 120000, // generous: a single prediction may wait on Ollama
  headers: { "Content-Type": "application/json" },
});

// Normalize backend error envelopes into a single Error message.
client.interceptors.response.use(
  (response) => response,
  (error) => {
    const data = error.response?.data;
    const message =
      data?.message ||
      data?.error ||
      error.message ||
      "Something went wrong. Please try again.";
    return Promise.reject(new Error(message));
  }
);

export default client;
