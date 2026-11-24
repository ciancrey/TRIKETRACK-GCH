// Save as: supabase/functions/sync-weather/index.ts
// Fetches Batangas City hourly forecast from Open-Meteo (free, no API key) and upserts public.weather_cache

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const OPEN_METEO_URL =
  "https://api.open-meteo.com/v1/forecast" +
  "?latitude=13.7565&longitude=121.0583" +
  "&hourly=temperature_2m,precipitation_probability,weather_code" +
  "&timezone=Asia%2FManila&forecast_days=2";

Deno.serve(async (req) => {
  if (req.method !== "POST" && req.method !== "GET") {
    return new Response("Method Not Allowed", { status: 405 });
  }

  try {
    const weatherRes = await fetch(OPEN_METEO_URL);
    if (!weatherRes.ok) {
      throw new Error(`Open-Meteo HTTP ${weatherRes.status}`);
    }
    const forecast = await weatherRes.json();

    const payload = {
      location: "Batangas City",
      hourly: forecast.hourly,
    };

    const supabase = createClient(
      Deno.env.get("SUPABASE_URL")!,
      Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!
    );

    const { error } = await supabase.from("weather_cache").upsert(
      {
        id: "batangas",
        payload,
        fetched_at: new Date().toISOString(),
      },
      { onConflict: "id" }
    );

    if (error) throw error;

    return new Response(
      JSON.stringify({ ok: true, id: "batangas", fetched_at: new Date().toISOString() }),
      { headers: { "Content-Type": "application/json" } }
    );
  } catch (err) {
    return new Response(
      JSON.stringify({ ok: false, error: err instanceof Error ? err.message : String(err) }),
      { status: 500, headers: { "Content-Type": "application/json" } }
    );
  }
});