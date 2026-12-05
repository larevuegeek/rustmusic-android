package dev.rustmusic.android.ui.mixes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.AppJson
import dev.rustmusic.android.data.SmartField
import dev.rustmusic.android.data.SmartLimit
import dev.rustmusic.android.data.SmartOperator
import dev.rustmusic.android.data.SmartRule
import dev.rustmusic.android.data.SmartRules
import dev.rustmusic.android.data.SmartVocabulary
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.plural
import dev.rustmusic.android.str
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.MixEditorRoute
import dev.rustmusic.android.ui.components.ChoiceMenu
import dev.rustmusic.android.ui.components.DetailScaffold
import dev.rustmusic.android.ui.components.Field
import dev.rustmusic.android.ui.components.GroupHeader
import dev.rustmusic.android.ui.components.GroupLabel
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.PrimaryButton
import dev.rustmusic.android.ui.components.RmBottomSheet
import dev.rustmusic.android.ui.components.Segmented
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.TopBarSpace
import dev.rustmusic.android.ui.components.TrackRow
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Tailles de tirage proposées. */
private val Sizes = listOf(30, 50, 100)

/** Les champs, rangés comme on y pense : la musique, vos écoutes, le son, le fichier. */
private val FieldGroups = listOf(
    R.string.mix_editor_group_music to listOf("genre", "artist", "album_artist", "album", "title", "year"),
    R.string.mix_editor_group_listening to listOf("favorite", "rating", "play_count", "last_played_at", "created_at"),
    R.string.mix_editor_group_sound to listOf("audio_format", "bits_per_sample", "sample_rate", "bitrate", "channels", "extension"),
    R.string.mix_editor_group_file to listOf("duration", "track_number", "disc_number", "file_size", "filename", "path", "is_available"),
)

/**
 * Les intitulés des champs, dans la langue de l'app. Le serveur ne les donne qu'en français :
 * un champ inconnu ici (ajouté plus tard au serveur) garde l'intitulé du serveur.
 */
private val FieldLabels: Map<String, Int> = mapOf(
    "title" to R.string.mix_field_title,
    "artist" to R.string.mix_field_artist,
    "album" to R.string.mix_field_album,
    "album_artist" to R.string.mix_field_album_artist,
    "genre" to R.string.mix_field_genre,
    "year" to R.string.mix_field_year,
    "audio_format" to R.string.mix_field_audio_format,
    "extension" to R.string.mix_field_extension,
    "filename" to R.string.mix_field_filename,
    "path" to R.string.mix_field_path,
    "duration" to R.string.mix_field_duration,
    "rating" to R.string.mix_field_rating,
    "play_count" to R.string.mix_field_play_count,
    "track_number" to R.string.mix_field_track_number,
    "disc_number" to R.string.mix_field_disc_number,
    "bitrate" to R.string.mix_field_bitrate,
    "sample_rate" to R.string.mix_field_sample_rate,
    "bits_per_sample" to R.string.mix_field_bits_per_sample,
    "channels" to R.string.mix_field_channels,
    "file_size" to R.string.mix_field_file_size,
    "created_at" to R.string.mix_field_created_at,
    "last_played_at" to R.string.mix_field_last_played_at,
    "favorite" to R.string.mix_field_favorite,
    "is_available" to R.string.mix_field_is_available,
)

/** Les intitulés des opérateurs, dans la langue de l'app ; un opérateur inconnu garde celui du serveur. */
private val OperatorLabels: Map<String, Int> = mapOf(
    "contains" to R.string.mix_op_contains,
    "not_contains" to R.string.mix_op_not_contains,
    "is" to R.string.mix_op_is,
    "is_not" to R.string.mix_op_is_not,
    "starts_with" to R.string.mix_op_starts_with,
    "ends_with" to R.string.mix_op_ends_with,
    "is_empty" to R.string.mix_op_is_empty,
    "is_not_empty" to R.string.mix_op_is_not_empty,
    "eq" to R.string.mix_op_eq,
    "neq" to R.string.mix_op_neq,
    "gt" to R.string.mix_op_gt,
    "gte" to R.string.mix_op_gte,
    "lt" to R.string.mix_op_lt,
    "lte" to R.string.mix_op_lte,
    "between" to R.string.mix_op_between,
    "before" to R.string.mix_op_before,
    "after" to R.string.mix_op_after,
    "in_last" to R.string.mix_op_in_last,
    "not_in_last" to R.string.mix_op_not_in_last,
    "is_true" to R.string.mix_op_is_true,
    "is_false" to R.string.mix_op_is_false,
    "in_top_played" to R.string.mix_op_in_top_played,
)

@Composable
private fun SmartField.text(): String = FieldLabels[key]?.let { stringResource(it) } ?: label

@Composable
private fun SmartOperator.text(): String = OperatorLabels[key]?.let { stringResource(it) } ?: label

/** Un ingrédient en cours d'édition ; un groupe venu du bureau reste tel quel ([raw]). */
@Serializable
internal data class Ingredient(
    val field: String,
    val op: String,
    val a: String = "",
    val b: String = "",
    val raw: SmartRule? = null,
)

internal fun SmartRule.toIngredient(): Ingredient {
    if (isGroup || field == null || op == null) return Ingredient("", "", raw = this)
    val v = value
    return when {
        v is JsonArray -> Ingredient(field, op, v.getOrNull(0)?.jsonPrimitive?.contentOrNull.orEmpty(), v.getOrNull(1)?.jsonPrimitive?.contentOrNull.orEmpty())
        v is JsonPrimitive -> Ingredient(field, op, v.contentOrNull.orEmpty())
        else -> Ingredient(field, op)
    }
}

/**
 * Les ingrédients complets, en règles pour le serveur (comme le bureau : les vides sont ignorés).
 * [limit] : par défaut un tirage au hasard de [size] titres ; celui d'origine si la taille n'a pas changé.
 */
internal fun rulesOf(
    list: List<Ingredient>, vocab: SmartVocabulary, match: String, size: Int,
    limit: SmartLimit? = SmartLimit(size, "random", false),
): SmartRules {
    val rules = list.mapNotNull { ing ->
        ing.raw?.let { return@mapNotNull it }
        val arity = vocab.operator(ing.field, ing.op)?.arity ?: 1
        when (arity) {
            0 -> SmartRule(ing.field, ing.op)
            2 -> if (ing.a.isBlank() || ing.b.isBlank()) null else SmartRule(ing.field, ing.op, JsonArray(listOf(JsonPrimitive(ing.a.trim()), JsonPrimitive(ing.b.trim()))))
            else -> if (ing.a.isBlank()) null else SmartRule(ing.field, ing.op, JsonPrimitive(ing.a.trim()))
        }
    }
    return SmartRules(match, rules, limit)
}

/** Les ingrédients gardés à la rotation, en JSON (les groupes du bureau compris). */
private val IngredientsSaver = Saver<SnapshotStateList<Ingredient>, String>(
    save = { AppJson.encodeToString(ListSerializer(Ingredient.serializer()), it.toList()) },
    restore = { mutableStateListOf<Ingredient>().apply { addAll(AppJson.decodeFromString(ListSerializer(Ingredient.serializer()), it)) } },
)

/** « Tous » : un tirage d'origine sans nombre de titres. */
private const val AllTracks = 0

internal fun SmartVocabulary.field(key: String): SmartField? = fields.firstOrNull { it.key == key }
internal fun SmartVocabulary.operators(field: String): List<SmartOperator> = operators[field(field)?.kind ?: "text"].orEmpty()
internal fun SmartVocabulary.operator(field: String, op: String): SmartOperator? = operators(field).firstOrNull { it.key == op }

private data class EditorData(val vocab: SmartVocabulary, val name: String, val color: String?, val rules: SmartRules?)

/**
 * Créer ou modifier un de vos mix : un nom, des ingrédients (champ, opérateur, valeur), « tous »
 * ou « au moins un », la taille du tirage. Le nombre de titres qui suivent les ingrédients et un
 * aperçu se mettent à jour pendant la saisie.
 */
@Composable
fun MixEditorScreen(route: MixEditorRoute) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<EditorData?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    // La saisie survit à la rotation ; le serveur ne la remplit qu'une fois
    var filled by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var match by rememberSaveable { mutableStateOf("all") }
    var size by rememberSaveable { mutableIntStateOf(50) }
    val ingredients = rememberSaveable(saver = IngredientsSaver) { mutableStateListOf() }
    var count by remember { mutableStateOf<Long?>(null) }
    var preview by remember { mutableStateOf<List<Track>>(emptyList()) }
    var checking by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var pickFieldFor by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(route.id) {
        catching {
            val vocab = app.repository.smartVocabulary()
            if (route.id == null) EditorData(vocab, "", null, null)
            else {
                val mix = app.repository.customMixes().firstOrNull { it.id == route.id }
                EditorData(vocab, mix?.name.orEmpty(), mix?.color, app.repository.mixRules(route.id))
            }
        }.onSuccess { d ->
            data = d
            if (filled) return@onSuccess
            filled = true
            name = d.name
            match = d.rules?.match ?: "all"
            // La taille d'origine, même hors des choix proposés (un mix de 25 ou 200 titres du bureau)
            size = if (d.rules == null) 50 else d.rules.limit?.count ?: AllTracks
            ingredients.clear()
            ingredients.addAll(d.rules?.rules?.map { it.toIngredient() }.orEmpty().ifEmpty { listOf(Ingredient("genre", "contains")) })
        }.onFailure { loadError = it.readable() }
    }

    val vocab = data?.vocab
    // La taille d'origine reste proposée ; tant qu'elle est choisie, le tirage d'origine (nombre,
    // tri et ordre) est renvoyé tel quel
    val originalRules = data?.rules
    val originalSize = originalRules?.let { it.limit?.count ?: AllTracks }
    val sizes = (Sizes + listOfNotNull(originalSize)).distinct().sorted()
    val rules = vocab?.let {
        if (originalRules != null && size == originalSize) rulesOf(ingredients.toList(), it, match, size, originalRules.limit)
        else rulesOf(ingredients.toList(), it, match, size)
    }

    // Le compte et l'aperçu suivent la saisie (après une courte pause)
    LaunchedEffect(rules) {
        if (rules == null) return@LaunchedEffect
        if (rules.rules.isEmpty()) { count = null; preview = emptyList(); problem = null; checking = false; return@LaunchedEffect }
        delay(350)
        checking = true
        try {
            catching { app.repository.countRules(rules) to app.repository.previewRules(rules) }
                .onSuccess { (n, p) -> count = n; preview = p.take(5); problem = null }
                .onFailure { count = null; preview = emptyList(); problem = it.readable() }
        } finally {
            // Aussi quand une nouvelle saisie annule celle-ci : l'indicateur ne reste jamais bloqué
            checking = false
        }
    }

    fun save() {
        val r = rules ?: return
        when {
            name.isBlank() -> { problem = str(R.string.mix_editor_name_required); return }
            r.rules.isEmpty() -> { problem = str(R.string.mix_editor_ingredient_required); return }
        }
        saving = true
        scope.launch {
            catching { app.repository.saveMix(route.id, name.trim(), data?.color ?: "#a855f7", r) }
                .onSuccess {
                    nav.toast(if (route.id == null) str(R.string.mix_editor_created, name.trim()) else str(R.string.mix_editor_saved))
                    nav.back()
                }
                .onFailure { problem = it.readable() }
            saving = false
        }
    }

    DetailScaffold(stringResource(if (route.id == null) R.string.mix_editor_new else R.string.mix_edit), maxContentWidth = 760.dp) {
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                TopBarSpace()
                GroupLabel(stringResource(R.string.mix_tag_yours))
                Spacer(Modifier.height(4.dp))
                Text(stringResource(if (route.id == null) R.string.mix_editor_new else R.string.mix_edit), style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.mix_editor_intro),
                    color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (vocab == null) {
            item {
                Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                    if (loadError != null) Text(loadError!!, color = Rm.colors.danger, style = MaterialTheme.typography.bodyMedium)
                    else CircularProgressIndicator(color = Rm.colors.accent, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                }
            }
            return@DetailScaffold
        }

        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
                Field(name, { name = it; problem = null }, stringResource(R.string.mix_editor_name))
            }
        }

        item { GroupHeader(stringResource(R.string.mix_editor_ingredients)) }
        item {
            Grouped {
                ingredients.forEachIndexed { i, ing ->
                    if (i > 0) Separator(start = 16.dp)
                    IngredientRow(
                        ing, vocab,
                        removable = ingredients.size > 1,
                        onPickField = { pickFieldFor = i },
                        onChange = { ingredients[i] = it },
                        onRemove = { ingredients.removeAt(i) },
                    )
                }
                Separator(start = 16.dp)
                Row(
                    Modifier.fillMaxWidth().clickable { ingredients.add(Ingredient("genre", "contains")) }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, null, tint = Rm.colors.accent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.mix_editor_add_ingredient), color = Rm.colors.accentText, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        if (ingredients.size > 1) item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp)) {
                Text(stringResource(R.string.mix_editor_match_label), color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                val matchAll = stringResource(R.string.mix_editor_match_all)
                val matchAny = stringResource(R.string.mix_editor_match_any)
                Segmented(listOf("all", "any"), match, { if (it == "all") matchAll else matchAny }, { match = it })
            }
        }

        item { GroupHeader(stringResource(R.string.mix_editor_size)) }
        item {
            val sizeLabels = sizes.associateWith { if (it == AllTracks) stringResource(R.string.mix_editor_size_all) else plural(R.plurals.mix_tracks, it) }
            Segmented(sizes, size, { sizeLabels.getValue(it) }, { size = it }, Modifier.padding(horizontal = 20.dp))
        }

        item { GroupHeader(stringResource(R.string.mix_editor_preview)) }
        item {
            Grouped {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                rules?.rules.isNullOrEmpty() -> stringResource(R.string.mix_editor_incomplete)
                                count == null -> "…"
                                count == 0L -> stringResource(R.string.mix_editor_no_match)
                                else -> plural(R.plurals.mix_editor_matching, count!!)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        if ((count ?: 0) > 0) Text(
                            plural(R.plurals.mix_editor_drawn_daily, if (size == AllTracks) count!! else minOf(size.toLong(), count!!)),
                            color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (checking) CircularProgressIndicator(color = Rm.colors.accent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                }
                preview.forEachIndexed { i, t ->
                    TrackRow(t, onClick = { app.player.play(preview, i) }, divider = true)
                }
            }
        }

        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 32.dp)) {
                problem?.let {
                    Text(it, color = Rm.colors.danger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
                }
                PrimaryButton(
                    stringResource(if (route.id == null) R.string.mix_editor_create else R.string.mix_editor_save), Icons.Rounded.Check, onClick = ::save,
                    modifier = Modifier.fillMaxWidth(), busy = saving,
                )
            }
        }
    }

    pickFieldFor?.let { index ->
        FieldSheet(vocab ?: return@let, ingredients.getOrNull(index)?.field, onDismiss = { pickFieldFor = null }) { key ->
            val ops = vocab.operators(key)
            val current = ingredients[index]
            ingredients[index] = Ingredient(key, ops.firstOrNull { it.key == current.op }?.key ?: ops.firstOrNull()?.key ?: "is")
            pickFieldFor = null
        }
    }
}

/** Un ingrédient : le champ et l'opérateur en menus, puis la ou les valeurs. */
@Composable
private fun IngredientRow(
    ing: Ingredient, vocab: SmartVocabulary, removable: Boolean,
    onPickField: () -> Unit, onChange: (Ingredient) -> Unit, onRemove: () -> Unit,
) {
    val c = Rm.colors
    if (ing.raw != null) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Layers, null, tint = c.secondary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(plural(R.plurals.mix_editor_group_rules, ing.raw.rules?.size ?: 0), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.mix_editor_group_from_desktop), color = c.secondary, style = MaterialTheme.typography.bodySmall)
            }
            if (removable) RemoveButton(onRemove)
        }
        return
    }
    val field = vocab.field(ing.field)
    val ops = vocab.operators(ing.field)
    val op = ops.firstOrNull { it.key == ing.op }
    var opMenu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MenuChip(field?.text() ?: ing.field, accent = true, onClick = onPickField)
            Spacer(Modifier.width(6.dp))
            Box {
                MenuChip(op?.text() ?: ing.op, accent = false) { opMenu = true }
                ChoiceMenu(
                    opMenu, field?.text() ?: stringResource(R.string.mix_editor_condition), ops.map { it.text() }, ops.indexOfFirst { it.key == ing.op }.coerceAtLeast(0),
                    onDismiss = { opMenu = false }, width = 260.dp, offsetY = 40.dp,
                ) { i ->
                    opMenu = false
                    val next = ops[i]
                    onChange(ing.copy(op = next.key, b = if (next.arity == 2) ing.b else ""))
                }
            }
            Spacer(Modifier.weight(1f))
            if (removable) RemoveButton(onRemove)
        }
        val arity = op?.arity ?: 1
        if (arity > 0) {
            val numeric = field?.kind == "number" || ing.op in setOf("in_last", "not_in_last", "in_top_played")
            val keyboard = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text)
            val hint = when {
                ing.op in setOf("in_last", "not_in_last") -> stringResource(R.string.mix_editor_days)
                ing.op == "in_top_played" -> stringResource(R.string.mix_editor_track_count)
                field?.kind == "date" -> stringResource(R.string.mix_editor_date_hint)
                else -> field?.text() ?: stringResource(R.string.mix_editor_value)
            }
            Column(Modifier.padding(end = 8.dp, top = 2.dp)) {
                if (arity == 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) { Field(ing.a, { onChange(ing.copy(a = it)) }, stringResource(R.string.mix_editor_from), keyboard) }
                        Box(Modifier.weight(1f)) { Field(ing.b, { onChange(ing.copy(b = it)) }, stringResource(R.string.mix_editor_to), keyboard) }
                    }
                } else {
                    Field(ing.a, { onChange(ing.copy(a = it)) }, hint, keyboard)
                }
            }
        }
    }
}

/** Petit menu en pastille : le champ (couleur d'accent) ou l'opérateur. */
@Composable
private fun MenuChip(text: String, accent: Boolean, onClick: () -> Unit) {
    val c = Rm.colors
    Row(
        Modifier.height(34.dp).clip(CircleShape)
            .background(if (accent) c.accentSoft else c.label.copy(alpha = 0.06f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text, color = if (accent) c.accentText else c.soft, style = MaterialTheme.typography.labelLarge,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
        )
        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = if (accent) c.accentText else c.secondary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun RemoveButton(onClick: () -> Unit) {
    val label = stringResource(R.string.mix_editor_remove_ingredient)
    Box(
        Modifier.size(36.dp).clip(CircleShape).clickable(onClickLabel = label, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.Close, label, tint = Rm.colors.secondary, modifier = Modifier.size(20.dp)) }
}

/** Le choix du champ : les champs du serveur, rangés par thème. */
@Composable
private fun FieldSheet(vocab: SmartVocabulary, selected: String?, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val known = FieldGroups.flatMap { it.second }.toSet()
    val groups: List<Pair<Int, List<SmartField>>> = FieldGroups.map { (title, keys) -> title to keys.mapNotNull { vocab.field(it) } } +
        listOf(R.string.mix_editor_group_other to vocab.fields.filter { it.key !in known })
    RmBottomSheet(onDismiss) {
        Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Text(stringResource(R.string.mix_editor_ingredient), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 4.dp))
            groups.filter { it.second.isNotEmpty() }.forEach { (title, fields) ->
                GroupHeader(stringResource(title))
                Grouped {
                    fields.forEachIndexed { i, f ->
                        if (i > 0) Separator(start = 16.dp)
                        Row(
                            Modifier.fillMaxWidth().clickable { onPick(f.key) }.padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(f.text(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            if (f.key == selected) Icon(Icons.Rounded.Check, null, tint = Rm.colors.accent, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}
