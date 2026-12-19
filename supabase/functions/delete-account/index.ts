// Supabase Edge Function: istifadəçinin öz hesabını silir (Google Play "hesabı silmək" tələbi).
// Yerləşdirmə:  supabase functions deploy delete-account --project-ref rhdfijmephdocxksfsix
// (JWT yoxlaması açıq qalmalıdır: --no-verify-jwt YAZMAYIN.)
// SUPABASE_URL, SUPABASE_ANON_KEY, SUPABASE_SERVICE_ROLE_KEY Supabase tərəfindən avtomatik verilir.
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { ...cors, "Content-Type": "application/json" } });

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return json(405, { error: "method_not_allowed" });

  const auth = req.headers.get("Authorization") ?? "";
  if (!auth.toLowerCase().startsWith("bearer ")) return json(401, { error: "unauthorized" });

  const url = Deno.env.get("SUPABASE_URL")!;
  const anon = Deno.env.get("SUPABASE_ANON_KEY")!;
  const service = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;

  // 1) Kimin sorğu göndərdiyini istifadəçinin öz tokeni ilə yoxla (başqasının hesabını silmək olmaz).
  const userClient = createClient(url, anon, { global: { headers: { Authorization: auth } } });
  const { data, error } = await userClient.auth.getUser();
  if (error || !data.user) return json(401, { error: "unauthorized" });

  // 2) Yalnız həmin istifadəçini sil.
  // Qeyd: auth.users-ə bağlı cədvəllər (profiles və s.) "on delete cascade" olmalıdır,
  // əks halda silmə xəta verər. Cascade yoxdursa, burada əvvəlcə həmin cədvəllərdən
  // data.user.id üzrə sətirləri silin (admin.from("profiles").delete().eq("id", data.user.id)).
  const admin = createClient(url, service);
  const { error: delErr } = await admin.auth.admin.deleteUser(data.user.id);
  if (delErr) return json(500, { error: "delete_failed" });

  return json(200, { ok: true });
});
