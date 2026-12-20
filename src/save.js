// Efficient IndexedDB persistence using compact modified-chunk delta bitsets (2 KB / chunk!)

const DB_NAME = 'pixellith_10m_db';
const DB_VERSION = 1;
const STORE = 'saves';
const SLOT_KEY = 'autosave_v1';

function openDB() {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE)) db.createObjectStore(STORE);
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

export async function saveGameState(payload) {
  try {
    const db = await openDB();
    await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE, 'readwrite');
      tx.objectStore(STORE).put(payload, SLOT_KEY);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
    db.close();
    return true;
  } catch (err) {
    console.warn('Save failed:', err);
    return false;
  }
}

export async function loadGameState() {
  try {
    const db = await openDB();
    const result = await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE, 'readonly');
      const req = tx.objectStore(STORE).get(SLOT_KEY);
      req.onsuccess = () => resolve(req.result || null);
      req.onerror = () => reject(req.error);
    });
    db.close();
    return result;
  } catch (err) {
    console.warn('Load failed:', err);
    return null;
  }
}

export async function clearGameState() {
  try {
    const db = await openDB();
    await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE, 'readwrite');
      tx.objectStore(STORE).delete(SLOT_KEY);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
    db.close();
  } catch (_) {}
}

export function exportSaveJSON(payload) {
  const packed = {
    ...payload,
    fog: payload.fog ? Array.from(payload.fog) : [],
    chunks: payload.chunks.map((c) => ({
      cIdx: c.cIdx,
      b64: bytesToBase64(c.bitset),
    })),
  };
  return JSON.stringify(packed);
}

export function importSaveJSON(jsonStr) {
  const raw = JSON.parse(jsonStr);
  return {
    ...raw,
    fog: raw.fog ? new Uint8Array(raw.fog) : null,
    chunks: Array.isArray(raw.chunks)
      ? raw.chunks.map((c) => ({ cIdx: c.cIdx, bitset: base64ToBytes(c.b64) }))
      : [],
  };
}

function bytesToBase64(bytes) {
  let bin = '';
  const chunk = 8192;
  for (let i = 0; i < bytes.length; i += chunk) {
    bin += String.fromCharCode(...bytes.subarray(i, i + chunk));
  }
  return btoa(bin);
}

function base64ToBytes(b64) {
  const bin = atob(b64);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}
