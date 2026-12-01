package com.batstate.triketrack.data

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

val supabase = createSupabaseClient(
    supabaseUrl = "https://ysvdxpzpvesbkmsdthgp.supabase.co",
    supabaseKey = "sb_publishable_OP6X1twwYkRu_EcPZt6M1g_R_tSsyaE"
) {
    install(Auth)
    install(Postgrest)
    install(Realtime)
    install(Storage)
}