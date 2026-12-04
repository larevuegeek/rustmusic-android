package dev.rustmusic.android.ui.components

import androidx.annotation.DrawableRes
import dev.rustmusic.android.R
import java.text.Normalizer

/**
 * Une icône qui évoque le genre, du plus précis au plus général : la même règle et les mêmes
 * icônes Phosphor « duotone » que RustMusic 0.5 sur le bureau (mapper/home/home_genres.rs).
 */
@DrawableRes
fun genreIconRes(name: String): Int {
    val n = Normalizer.normalize(name.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
    fun has(vararg words: String) = words.any { it in n }
    return when {
        has("comedie musicale", "musical", "stage & screen") -> R.drawable.ph_mask_happy_duotone
        has("film", "soundtrack", "bande originale", "bande-originale", "score", "ost", "games") -> R.drawable.ph_film_slate_duotone
        has("humour", "humor", "comedy") -> R.drawable.ph_mask_happy_duotone
        has("spoken word", "poesie") -> R.drawable.ph_megaphone_duotone
        has("metal", "gothi", "stoner", "doom") -> R.drawable.ph_skull_duotone
        has("hard rock", "hardrock", "hark rock") -> R.drawable.ph_lightning_duotone
        has("grunge") -> R.drawable.ph_drop_duotone
        has("punk", "ska") -> R.drawable.ph_flame_duotone
        has("psyche") -> R.drawable.ph_rainbow_duotone
        has("progressi") -> R.drawable.ph_planet_duotone
        has("new wave", "synthwave", "80s", "annees 80") -> R.drawable.ph_cassette_tape_duotone
        has("rap", "trap") -> R.drawable.ph_microphone_stage_duotone
        has("hip hop", "hip-hop", "hiphop") -> R.drawable.ph_headphones_duotone
        has("jazz", "swing", "bebop", "lounge") -> R.drawable.ph_martini_duotone
        has("disco", "funk") -> R.drawable.ph_disco_ball_duotone
        has("r&b", "r & b", "rnb", "rhythm and blues", "soul") -> R.drawable.ph_heart_duotone
        has("blues") -> R.drawable.ph_guitar_duotone
        has("downtempo", "chill", "ambient", "trip hop", "trip-hop", "new age", "relax") -> R.drawable.ph_cloud_moon_duotone
        has("house") -> R.drawable.ph_speaker_hifi_duotone
        has("dance", "club") -> R.drawable.ph_disco_ball_duotone
        has("electr", "techno", "trance", "edm", "synth") -> R.drawable.ph_waveform_duotone
        has("reggae", "dub") -> R.drawable.ph_leaf_duotone
        has("country", "western", "bluegrass") -> R.drawable.ph_cactus_duotone
        has("folk", "acoustic", "singer-songwriter", "singer songwriter") -> R.drawable.ph_campfire_duotone
        has("classi", "opera", "baroque", "orchest", "symphon", "instrumental", "piano") -> R.drawable.ph_piano_keys_duotone
        has("chanson", "variete", "french", "francais", "franzosisch") -> R.drawable.ph_microphone_duotone
        has("latin", "salsa", "bossa", "tango") -> R.drawable.ph_pepper_duotone
        has("monde", "world", "afro") -> R.drawable.ph_globe_hemisphere_west_duotone
        has("gospel", "religi", "christian", "spiritu") -> R.drawable.ph_church_duotone
        has("enfant", "child", "kids", "comptine") -> R.drawable.ph_balloon_duotone
        has("noel", "christmas", "xmas") -> R.drawable.ph_tree_evergreen_duotone
        has("indie", "inde", "alternati", "alt ", "college") -> R.drawable.ph_vinyl_record_duotone
        has("top ", "hits") -> R.drawable.ph_shooting_star_duotone
        has("pop") -> R.drawable.ph_sparkle_duotone
        has("rock", "garage") -> R.drawable.ph_guitar_duotone
        else -> R.drawable.ph_music_notes_duotone
    }
}
