import { getToken } from "@/utils/auth";
import request from "@/utils/request";

export {
  getSchemaReady,
  ontologyExists,
  deleteOntology
} from "../api";

export function getBuildSession(params) {
  return request({
    url: "/ontology/build/session",
    method: "get",
    params
  });
}

export function getBuildInventory(params) {
  return request({
    url: "/ontology/build/inventory",
    method: "get",
    params
  });
}

const BASE = process.env.VUE_APP_BASE_API;
const SSE_TIMEOUT_MS = 30 * 60 * 1000;

function authHeaders(extra = {}) {
  const headers = { "Content-Type": "application/json", Accept: "text/event-stream", ...extra };
  const token = getToken();
  if (token) headers.Authorization = "Bearer " + token;
  return headers;
}

async function consumeSse(response, onEvent) {
  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = "";
  let eventName = "";
  let dataLines = [];

  const flush = () => {
    if (!dataLines.length && !eventName) return;
    const content = dataLines.join("\n");
    dataLines = [];
    let parsed = content;
    if (content) {
      try {
        parsed = JSON.parse(content);
        if (typeof parsed === "string") {
          try { parsed = JSON.parse(parsed); } catch (e) { /* keep */ }
        }
      } catch (e) {
        parsed = content;
      }
    }
    onEvent(eventName || "message", parsed);
    eventName = "";
  };

  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      const lines = buffer.split(/\r?\n/);
      buffer = lines.pop() || "";
      for (const line of lines) {
        if (line.startsWith("event:")) {
          eventName = line.substring(6).trim();
        } else if (line.startsWith("data:")) {
          let content = line.substring(5);
          if (content.startsWith(" ")) content = content.substring(1);
          dataLines.push(content);
        } else if (line.trim() === "") {
          flush();
        }
      }
    }
    flush();
  } finally {
    reader.cancel().catch(() => {});
  }
}

async function postSse(url, body, onEvent, onError) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), SSE_TIMEOUT_MS);
  try {
    const response = await fetch(BASE + url, {
      method: "POST",
      headers: authHeaders(),
      body: JSON.stringify(body),
      signal: controller.signal
    });
    if (!response.ok) {
      const text = await response.text();
      throw new Error(text || "HTTP " + response.status);
    }
    await consumeSse(response, onEvent);
  } catch (e) {
    if (onError) onError(e);
    else throw e;
  } finally {
    clearTimeout(timer);
  }
}

export function analyzeStream(data, onEvent, onError) {
  return postSse(
    "/ontology/build/analyze/stream",
    data,
    (event, payload) => onEvent(event, payload),
    onError
  );
}

export function generateStream(data, onEvent, onError) {
  return postSse(
    "/ontology/build/generate/stream",
    data,
    (event, payload) => onEvent(event, payload),
    onError
  );
}

export function reanalyzeObjectAnalyzeStream(data, onEvent, onError) {
  return postSse(
    "/ontology/build/reanalyze-object/analyze/stream",
    data,
    (event, payload) => onEvent(event, payload),
    onError
  );
}

export function reanalyzeObjectGenerateStream(data, onEvent, onError) {
  return postSse(
    "/ontology/build/reanalyze-object/generate/stream",
    data,
    (event, payload) => onEvent(event, payload),
    onError
  );
}

export function uploadBuildMaterial(dsId, file) {
  const form = new FormData();
  form.append("file", file);
  return request({
    url: "/ontology/build/material/upload",
    method: "post",
    params: { dsId },
    data: form,
    headers: { "Content-Type": "multipart/form-data", repeatSubmit: false }
  });
}

export function listBuildMaterials(dsId) {
  return request({
    url: "/ontology/build/material/list",
    method: "get",
    params: { dsId }
  });
}

export function deleteBuildMaterial(dsId, id) {
  return request({
    url: "/ontology/build/material/" + id,
    method: "delete",
    params: { dsId }
  });
}
