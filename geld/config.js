// =====================================================================
//  Einstellungen der Geld-App – Zugangsdaten aus Supabase eintragen
//  (Supabase → Project Settings → API)
//
//  Solange hier nichts eingetragen ist, läuft die App im DEMO-MODUS:
//  Daten werden nur im Browser dieses Geräts gespeichert, ohne Sync.
//
//  Am besten ein eigenes Supabase-Projekt nehmen (Tabellen: schema.sql).
// =====================================================================

window.APP_CONFIG = {
  APP_ID: "geld",         // nicht ändern
  SUPABASE_URL: "",       // z.B. "https://abcdefgh.supabase.co"
  SUPABASE_ANON_KEY: "",  // der lange "anon public" Schlüssel
  NAME: "Geld",
};
