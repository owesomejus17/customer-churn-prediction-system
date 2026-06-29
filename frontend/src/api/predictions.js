import client from "./client";

/** Score a single customer. Returns the enriched PredictionResultDto. */
export async function predictSingle(profile) {
  const { data } = await client.post("/api/predictions/single", profile);
  return data;
}

/** Upload a CSV for batch scoring. Returns BulkUploadResultDto. */
export async function uploadCsv(file) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await client.post("/api/predictions/upload", form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}

/** Fetch recent prediction history. */
export async function getHistory(limit = 100) {
  const { data } = await client.get("/api/predictions/history", {
    params: { limit },
  });
  return data;
}
