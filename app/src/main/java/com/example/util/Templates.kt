package com.example.util

import com.example.data.Note
import com.example.data.NoteColor
import com.example.data.NoteTemplate
import com.example.data.NoteType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object Templates {
    private val indoLocale = Locale.forLanguageTag("id-ID")

    fun todayIndonesian(): String =
        SimpleDateFormat("EEEE, d MMMM yyyy", indoLocale).format(Date())

    const val HTML5_SKELETON: String = """<!DOCTYPE html>
<html lang="id">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Halaman baru</title>
  <style>
    body{font-family:system-ui,sans-serif;margin:0;padding:24px;line-height:1.6}
  </style>
</head>
<body>
  <h1>Halo, dunia</h1>
  <p>Tulis HTML5 di sini.</p>
</body>
</html>
"""

    const val HTML5_DEMO: String = """<!DOCTYPE html>
<html lang="id">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Contoh HTML5</title>
  <style>
    body{font-family:system-ui,sans-serif;margin:0;padding:24px;line-height:1.6;background:#f3f8f8;color:#12303a}
    header{margin-bottom:16px}
    main{display:grid;gap:16px;max-width:560px}
    section{background:#fff;border-radius:14px;padding:16px;box-shadow:0 6px 18px -10px #0004}
    button{background:#2a7a82;color:#fff;border:0;border-radius:10px;padding:10px 16px;font:inherit;cursor:pointer}
    input{padding:9px 12px;border:1px solid #b9d2d4;border-radius:10px;font:inherit;width:100%;box-sizing:border-box;margin-bottom:10px}
  </style>
</head>
<body>
  <header><h1>Contoh HTML5</h1><p>Elemen semantik, formulir, dan JavaScript.</p></header>
  <main>
    <section>
      <h2>Salam</h2>
      <label for="nama">Namamu</label>
      <input id="nama" placeholder="Tulis nama…">
      <button id="sapa" type="button">Sapa</button>
      <p id="hasil" aria-live="polite"></p>
    </section>
  </main>
  <script>
    document.getElementById("sapa").addEventListener("click",function(){
      var n=document.getElementById("nama").value||"teman";
      document.getElementById("hasil").textContent="Halo, "+n+"!";
    });
  </script>
</body>
</html>
"""

    val all: List<NoteTemplate> = listOf(
        NoteTemplate(
            id = "blank",
            name = "Catatan kosong",
            titleProvider = { "" },
            body = ""
        ),
        NoteTemplate(
            id = "journal",
            name = "Jurnal harian",
            titleProvider = { todayIndonesian() },
            body = "## Pagi\n- [ ] Satu hal yang ingin kuselesaikan hari ini\n\n## Syukur\n1. \n2. \n3. \n\n## Malam\nApa yang berjalan baik hari ini?\n"
        ),
        NoteTemplate(
            id = "meeting",
            name = "Catatan rapat",
            titleProvider = { "Rapat · " },
            body = "**Tanggal:** \n**Peserta:** \n\n## Agenda\n- \n\n## Keputusan\n- \n\n## Tindak lanjut\n- [ ] \n"
        ),
        NoteTemplate(
            id = "groceries",
            name = "Daftar belanja",
            titleProvider = { "Belanja" },
            body = "- [ ] Sayur\n- [ ] Buah\n- [ ] Telur\n- [ ] Kopi\n"
        ),
        NoteTemplate(
            id = "weekly",
            name = "Rencana pekan ini",
            titleProvider = { "Pekan ini" },
            body = "## Prioritas\n- [ ] \n- [ ] \n- [ ] \n\n## Jika sempat\n- [ ] \n"
        ),
        NoteTemplate(
            id = "html_blank",
            name = "Halaman HTML5 (kosong)",
            titleProvider = { "Halaman baru" },
            body = HTML5_SKELETON,
            type = NoteType.HTML
        ),
        NoteTemplate(
            id = "html_demo",
            name = "Halaman HTML5 (contoh)",
            titleProvider = { "Halaman contoh" },
            body = HTML5_DEMO,
            type = NoteType.HTML
        )
    )

    fun createSeedNotes(): List<Note> {
        val t = System.currentTimeMillis()
        return listOf(
            Note(
                id = UUID.randomUUID().toString(),
                title = "Selamat datang di Teduh",
                color = NoteColor.SAGE,
                pinned = true,
                tags = listOf("mulai"),
                body = "Teduh adalah ruang menulis yang pelan dan rapi. Semua catatanmu tersimpan otomatis.\n\n## Coba sekarang\n- [ ] Centang daftar ini lewat tombol pratinjau (ikon mata)\n- [ ] Tekan ikon fokus untuk menulis tanpa gangguan\n- [ ] Nyalakan suara hujan di menu kiri bawah\n- [ ] Kunci sebuah catatan dengan PIN lewat tombol titik tiga\n\n## Menulis dengan Markdown\nGunakan **tebal**, *miring*, `kode`, dan daftar. Tekan Enter di dalam daftar untuk melanjutkannya.\n\n> Menulis itu cara paling sederhana untuk menenangkan kepala.\n",
                created = t - 2000L,
                updated = t - 2000L
            ),
            Note(
                id = UUID.randomUUID().toString(),
                title = "Tiga hal baik hari ini",
                color = NoteColor.SAND,
                folder = "Jurnal",
                tags = listOf("syukur"),
                body = "1. Kopi pagi yang hangat\n2. Obrolan singkat dengan teman lama\n3. Langit sore yang jingga\n",
                created = t - 1000L,
                updated = t - 1000L
            )
        )
    }
}
