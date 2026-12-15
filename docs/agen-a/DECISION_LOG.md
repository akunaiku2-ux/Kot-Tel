# Decision log Agen A

## D-REA-001 — Belum memilih binding Telegram

- **Tanggal:** 2026-12-15 UTC.
- **Konteks:** A2 membandingkan TDLib resmi, tdlibx, tdlib-kmp, TDLight Java, dan Telegram4J MTProto; proyek target Kotlin Android arm64-v8a, Kotlin 2.4.10/JDK 17.
- **Opsi:** official Java/JNI, tdlibx wrapper, tdlib-kmp, TDLight Java, atau MTProto JVM.
- **Bukti:** official TDLib Java/JNI example dan Android native build docs; tdlibx Android Java wrapper dan satu static arm64 artifact; tdlib-kmp typed coroutine receiver but Kotlin 2.5/JDK 21/four ABIs; TDLight README Java 17–21 and desktop classifiers; Telegram4J internals not reviewed. Detail di `docs/agen-a/rea/{tdlib,tdlibx,tdlib-kmp,tdlight-java,Telegram4J}.md`.
- **Keputusan:** **tidak memilih/mengadopsi binding pada A2**. Diperlukan verifikasi ABI/alignment, Android packaging, request/update dispatch, multiple clients, auth and close lifecycle, license transitive components, artifact size and runtime memory before decision.
- **Cara membalikkan:** pada A4 jalankan prototipe peringkat terpilih di harness proyek/CI, dokumentasikan artifact hash/ELF alignment, test real account only when dedicated credentials exist, and compare lifecycle/memory. Tidak ada benchmark/live Telegram result saat ini.

## D-REA-002 — Bot API sample tidak diadopsi

- **Tanggal:** 2026-12-15 UTC.
- **Konteks:** CloudGallery memakai Telegram Bot API untuk upload/download.
- **Bukti:** `CloudGallery@9a55b2f5f253420cbd09f581263020f88bd1e24c: app/src/main/java/com/akslabs/cloudgallery/api/BotApi.kt:111-207,296-300`; master prompt A4 melarang Bot API untuk transfer.
- **Keputusan:** catat sebagai arsitektur pembanding saja; jangan adopsi atau menyalin kode. Tidak mengubah keputusan proyek.
- **Cara membalikkan:** tidak dapat dibalik tanpa perubahan eksplisit dari pemilik proyek terhadap batas Kotlin/Telegram architecture; tidak diasumsikan.