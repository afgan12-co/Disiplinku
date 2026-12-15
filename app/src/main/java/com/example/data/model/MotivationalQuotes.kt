package com.example.data.model

import java.time.LocalDate
import kotlin.math.abs

data class MotivationalQuote(
  val text: String,
  val author: String,
  val category: QuoteCategory,
)

object MotivationalQuotesCatalog {
  val quotes: List<MotivationalQuote> = listOf(
    MotivationalQuote(
      text = "Kedisiplinan adalah jembatan antara tujuan yang Anda impikan dan pencapaian yang nyata.",
      author = "Jim Rohn",
      category = QuoteCategory.KONSISTENSI,
    ),
    MotivationalQuote(
      text = "Kita adalah apa yang kita lakukan berulang kali. Keunggulan bukanlah tindakan sesaat, melainkan kebiasaan.",
      author = "Aristoteles",
      category = QuoteCategory.KONSISTENSI,
    ),
    MotivationalQuote(
      text = "Langkah kecil yang dijaga setiap hari jauh lebih kuat daripada semangat besar yang hanya bertahan seminggu.",
      author = "Prinsip Kaizen",
      category = QuoteCategory.KONSISTENSI,
    ),
    MotivationalQuote(
      text = "Jangan menunggu motivasi datang untuk bertindak; mulailah bertindak agar motivasi mengikuti Anda.",
      author = "Refleksi DisiplinKu",
      category = QuoteCategory.KETEKUNAN,
    ),
    MotivationalQuote(
      text = "Fokus berarti berani berkata tidak pada ratusan hal baik demi menyelesaikan satu hal yang paling penting.",
      author = "Steve Jobs",
      category = QuoteCategory.FOKUS,
    ),
    MotivationalQuote(
      text = "Cara Anda menjalani pagi hari menentukan kualitas kendali diri Anda sepanjang hari.",
      author = "Robin Sharma",
      category = QuoteCategory.FOKUS,
    ),
    MotivationalQuote(
      text = "Kebiasaan yang tertata rapi membebaskan pikiran dari kelelahan mengambil keputusan kecil setiap hari.",
      author = "James Clear",
      category = QuoteCategory.PENGEMBANGAN,
    ),
    MotivationalQuote(
      text = "Evaluasi diri setiap malam adalah kompas yang menjaga langkah esok tetap lurus menuju visi hidup Anda.",
      author = "Refleksi Stoik",
      category = QuoteCategory.PENGEMBANGAN,
    ),
    MotivationalQuote(
      text = "Ketekunan mengalahkan bakat ketika bakat tidak disertai latihan yang teratur.",
      author = "Tim Notke",
      category = QuoteCategory.KETEKUNAN,
    ),
    MotivationalQuote(
      text = "Menjaga janji kepada diri sendiri adalah fondasi tertinggi dari rasa percaya diri.",
      author = "Ed Mylett",
      category = QuoteCategory.PENGEMBANGAN,
    ),
    MotivationalQuote(
      text = "Jangan biarkan hari yang berat memutus rantai kebiasaan baik; lakukan versi paling sederhana sekalipun.",
      author = "Aturan Dua Menit",
      category = QuoteCategory.KONSISTENSI,
    ),
    MotivationalQuote(
      text = "Waktu yang Anda kendalikan dengan jadwal terstruktur akan kembali kepada Anda dalam bentuk ketenangan.",
      author = "Seneca",
      category = QuoteCategory.FOKUS,
    ),
    MotivationalQuote(
      text = "Rasa sakit karena disiplin hanya terasa sebentar, tetapi penyesalan karena menunda bertahan jauh lebih lama.",
      author = "Pepatah Disiplin",
      category = QuoteCategory.KETEKUNAN,
    ),
    MotivationalQuote(
      text = "Perubahan besar tidak terjadi dalam semalam; ia tumbuh diam-diam dari satu centang kebiasaan hari ini.",
      author = "Refleksi DisiplinKu",
      category = QuoteCategory.KONSISTENSI,
    ),
    MotivationalQuote(
      text = "Tuliskan pikiran Anda, ukur langkah Anda, dan rayakan setiap kemajuan sekecil apa pun.",
      author = "Peter Drucker",
      category = QuoteCategory.PENGEMBANGAN,
    ),
    MotivationalQuote(
      text = "Kualitas hidup Anda adalah cerminan dari rutinitas harian yang Anda pilih saat tidak ada yang mengawasi.",
      author = "Refleksi DisiplinKu",
      category = QuoteCategory.KETEKUNAN,
    ),
  )

  fun quoteFor(
    date: LocalDate = LocalDate.now(),
    offset: Int = 0,
    preferredCategory: QuoteCategory? = null,
  ): MotivationalQuote {
    val pool = if (preferredCategory == null) {
      quotes
    } else {
      quotes.filter { it.category == preferredCategory }.ifEmpty { quotes }
    }
    val seed = abs(date.toEpochDay().toInt() + offset)
    return pool[seed % pool.size]
  }
}
