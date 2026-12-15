package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.model.AppLanguage
import com.example.game.model.EndingType
import com.example.game.model.GameHudState
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsQuality
import com.example.game.model.InventoryItem
import com.example.game.model.ItemCategory
import com.example.game.model.Localization
import com.example.game.model.PuzzleType
import com.example.ui.theme.AgedPlaster
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.CharcoalMist
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.LanternGold
import com.example.ui.theme.MoonlightSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StoneSurface

@Composable
fun InventoryModal(
    hud: GameHudState,
    lang: AppLanguage,
    onUseBattery: (String) -> Unit,
    onClose: () -> Unit
) {
    var selectedItem by remember { mutableStateOf<InventoryItem?>(hud.inventory.firstOrNull()) }
    val ar = lang == AppLanguage.ARABIC

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.86f))
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            color = CharcoalMist,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, EmberAmber.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Localization.ui("inventory_title", lang),
                        style = MaterialTheme.typography.headlineMedium,
                        color = LanternGold
                    )
                    OutlinedButton(onClick = onClose, modifier = Modifier.testTag("close_inventory_button")) {
                        Text(Localization.ui("close", lang))
                    }
                }
                Spacer(Modifier.height(10.dp))

                if (hud.inventory.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(Localization.ui("empty_bag", lang), color = MoonlightSlate)
                    }
                } else {
                    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(hud.inventory, key = { it.id }) { item ->
                                val isSel = selectedItem?.id == item.id
                                Surface(
                                    onClick = { selectedItem = item },
                                    color = if (isSel) StoneSurface else ObsidianVoid.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (isSel) EmberAmber else MoonlightSlate.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (ar) item.nameAr else item.nameEn,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isSel) LanternGold else AgedPlaster
                                        )
                                        Text(
                                            text = item.category.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MoonlightSlate
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1.1f),
                            color = ObsidianVoid.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MoonlightSlate.copy(alpha = 0.2f))
                        ) {
                            val sel = selectedItem
                            if (sel != null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Text(if (ar) sel.nameAr else sel.nameEn, style = MaterialTheme.typography.headlineMedium, color = LanternGold)
                                    Spacer(Modifier.height(8.dp))
                                    Text(if (ar) sel.descAr else sel.descEn, style = MaterialTheme.typography.bodyLarge, color = AgedPlaster)

                                    val content = if (ar) sel.readableContentAr else sel.readableContentEn
                                    if (content != null) {
                                        Spacer(Modifier.height(14.dp))
                                        Surface(
                                            color = StoneSurface,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, EmberAmber.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = content,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = Color(0xFFF2E6CA),
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }

                                    if (sel.category == ItemCategory.POWER && sel.id.startsWith("battery")) {
                                        Spacer(Modifier.height(16.dp))
                                        Button(
                                            onClick = { onUseBattery(sel.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmberAmber, contentColor = ObsidianVoid),
                                            modifier = Modifier.testTag("use_battery_button")
                                        ) {
                                            Text(Localization.ui("use_battery", lang))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PuzzleModalRouter(
    puzzleType: PuzzleType,
    lang: AppLanguage,
    hasMedallion: Boolean,
    hasPhotoSolved: Boolean,
    onSubmitPadlock: (String) -> Boolean,
    onSolvePhoto: (Set<Int>) -> Unit,
    onSolveGenerator: () -> Unit,
    onSubmitSymbols: (List<String>) -> Boolean,
    onChooseEnding: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val ar = lang == AppLanguage.ARABIC
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(min = 380.dp, max = 560.dp),
            color = CharcoalMist,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, EmberAmber.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (puzzleType) {
                    PuzzleType.PADLOCK_4_DIGIT -> {
                        val digits = remember { mutableStateListOf(0, 0, 0, 0) }
                        var wrongMsg by remember { mutableStateOf(false) }
                        Text(
                            if (ar) "قفل الغرفة الثالثة (4 أرقام)" else "Bedroom 3 Padlock (4 Digits)",
                            style = MaterialTheme.typography.headlineMedium,
                            color = LanternGold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (ar) "تلميح: تذكر السنة المشؤومة في الرسالة القديمة" else "Hint: Enter the cursed year from the old letter",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MoonlightSlate
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (i in 0 until 4) {
                                Button(
                                    onClick = {
                                        digits[i] = (digits[i] + 1) % 10
                                        wrongMsg = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = StoneSurface, contentColor = LanternGold),
                                    modifier = Modifier.testTag("padlock_digit_$i")
                                ) {
                                    Text("${digits[i]}", style = MaterialTheme.typography.headlineMedium)
                                }
                            }
                        }
                        if (wrongMsg) {
                            Spacer(Modifier.height(8.dp))
                            Text(if (ar) "الرمز غير صحيح! أحدثت ضجة!" else "Wrong code! You made noise!", color = BloodCrimson)
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = onDismiss) { Text(Localization.ui("close", lang)) }
                            Button(
                                onClick = {
                                    val code = digits.joinToString("")
                                    if (!onSubmitPadlock(code)) wrongMsg = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmberAmber, contentColor = ObsidianVoid),
                                modifier = Modifier.testTag("padlock_submit_button")
                            ) {
                                Text(if (ar) "فتح القفل" else "Unlock")
                            }
                        }
                    }

                    PuzzleType.PHOTO_ASSEMBLY -> {
                        var placed by remember { mutableStateOf(setOf<Int>()) }
                        Text(
                            if (ar) "تركيب الصورة العائلية الممزقة" else "Assemble Torn Family Photo",
                            style = MaterialTheme.typography.headlineMedium,
                            color = LanternGold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (ar) "اضغط على الأجزاء الأربعة لترتيب الصورة وكشف الوجه المخدوش" else "Tap each quadrant to restore the torn family photograph",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MoonlightSlate,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (r in 0..1) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    for (c in 0..1) {
                                        val idx = r * 2 + c
                                        val done = placed.contains(idx)
                                        Button(
                                            onClick = {
                                                placed = placed + idx
                                                if (placed.size == 4) onSolvePhoto(placed)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (done) EmberAmber else StoneSurface,
                                                contentColor = if (done) ObsidianVoid else AgedPlaster
                                            ),
                                            modifier = Modifier
                                                .width(140.dp)
                                                .height(52.dp)
                                                .testTag("photo_piece_$idx")
                                        ) {
                                            Text(if (done) (if (ar) "مُركّب ✓" else "Placed ✓") else (if (ar) "جزء ${idx + 1}" else "Piece ${idx + 1}"))
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = onDismiss) { Text(Localization.ui("close", lang)) }
                    }

                    PuzzleType.GENERATOR_SWITCHBOARD -> {
                        var step by remember { mutableIntStateOf(0) }
                        Text(
                            if (ar) "تشغيل مولد الكهرباء" else "Start Electric Generator",
                            style = MaterialTheme.typography.headlineMedium,
                            color = LanternGold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (ar) "شغّل المفاتيح بالترتيب: 1. الوقود  2. الفيوز  3. التشغيل" else "Activate in order: 1. Fuel  2. Fuse  3. Ignition",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MoonlightSlate
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { if (step == 0) step = 1 },
                                enabled = step == 0,
                                modifier = Modifier.testTag("gen_fuel_btn")
                            ) { Text(if (ar) "1. صب الوقود" else "1. Fuel") }
                            Button(
                                onClick = { if (step == 1) step = 2 },
                                enabled = step == 1,
                                modifier = Modifier.testTag("gen_fuse_btn")
                            ) { Text(if (ar) "2. تركيب الفيوز" else "2. Fuse") }
                            Button(
                                onClick = { if (step == 2) onSolveGenerator() },
                                enabled = step == 2,
                                modifier = Modifier.testTag("gen_start_btn")
                            ) { Text(if (ar) "3. تشغيل" else "3. Start") }
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = onDismiss) { Text(Localization.ui("close", lang)) }
                    }

                    PuzzleType.SYMBOL_SEQUENCE -> {
                        val seq = remember { mutableStateListOf<String>() }
                        var err by remember { mutableStateOf(false) }
                        val symbols = listOf("MOON" to "☽ القمر", "EYE" to "◉ العين", "KEY" to "⚷ المفتاح", "SUN" to "☀ الشمس")
                        Text(
                            if (ar) "مذبح النقوش الأربعة" else "Four-Symbol Stone Altar",
                            style = MaterialTheme.typography.headlineMedium,
                            color = LanternGold
                        )
                        Text(
                            if (ar) "اختر الترتيب المذكور في دفتر العائلة (${seq.size}/4)" else "Select the order from the Family Diary (${seq.size}/4)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MoonlightSlate
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            symbols.forEach { (id, label) ->
                                Button(
                                    onClick = {
                                        err = false
                                        if (!seq.contains(id)) {
                                            seq += id
                                            if (seq.size == 4) {
                                                if (!onSubmitSymbols(seq.toList())) {
                                                    seq.clear()
                                                    err = true
                                                }
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (seq.contains(id)) EmberAmber else StoneSurface,
                                        contentColor = if (seq.contains(id)) ObsidianVoid else AgedPlaster
                                    ),
                                    modifier = Modifier.testTag("symbol_$id")
                                ) {
                                    Text(label)
                                }
                            }
                        }
                        if (err) {
                            Spacer(Modifier.height(8.dp))
                            Text(if (ar) "ترتيب خاطئ! ارتعد المكان!" else "Wrong sequence! The basement shakes!", color = BloodCrimson)
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = { seq.clear(); onDismiss() }) { Text(Localization.ui("close", lang)) }
                    }

                    PuzzleType.FINAL_TRUTH_CHOICE -> {
                        Text(
                            if (ar) "القرار الأخير" else "The Final Choice",
                            style = MaterialTheme.typography.headlineMedium,
                            color = LanternGold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (ar)
                                "الأدلة جاهزة: قلادة الحقيقة (${if (hasMedallion) "✓" else "✗"}) | الصورة العائلية (${if (hasPhotoSolved) "✓" else "✗"})."
                            else
                                "Evidence ready: Medallion (${if (hasMedallion) "✓" else "✗"}) | Family Photo (${if (hasPhotoSolved) "✓" else "✗"}).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MoonlightSlate
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { onChooseEnding(true) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmberAmber, contentColor = ObsidianVoid),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ending_liberate_button")
                        ) {
                            Text(if (ar) "كشف الحقيقة وتحرير الدار من اللعنة" else "Reveal Truth & Break the Curse")
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onChooseEnding(false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ending_flee_button")
                        ) {
                            Text(if (ar) "الهروب فوراً نحو الطريق الريفي" else "Flee Immediately to the Road")
                        }
                    }

                    PuzzleType.NONE -> Unit
                }
            }
        }
    }
}

@Composable
fun SettingsModal(
    settings: GameSettings,
    onUpdate: (GameSettings) -> Unit,
    onClose: () -> Unit
) {
    val lang = settings.language
    val ar = lang == AppLanguage.ARABIC
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            color = CharcoalMist,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MoonlightSlate.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(Localization.ui("settings", lang), style = MaterialTheme.typography.headlineMedium, color = LanternGold)
                    OutlinedButton(onClick = onClose, modifier = Modifier.testTag("close_settings_button")) {
                        Text(Localization.ui("close", lang))
                    }
                }
                Spacer(Modifier.height(10.dp))

                SettingSlider(Localization.ui("sfx_vol", lang), settings.sfxVolume) {
                    onUpdate(settings.copy(sfxVolume = it))
                }
                SettingSlider(Localization.ui("music_vol", lang), settings.musicVolume) {
                    onUpdate(settings.copy(musicVolume = it))
                }
                SettingSlider(Localization.ui("cam_sens", lang), settings.cameraSensitivity, 0.4f..2.2f) {
                    onUpdate(settings.copy(cameraSensitivity = it))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(Localization.ui("quality", lang), color = AgedPlaster)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            val label = when (q) {
                                GraphicsQuality.LOW -> if (ar) "منخفضة" else "Low"
                                GraphicsQuality.MEDIUM -> if (ar) "متوسطة" else "Medium"
                                GraphicsQuality.HIGH -> if (ar) "عالية" else "High"
                            }
                            Button(
                                onClick = { onUpdate(settings.copy(quality = q)) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (settings.quality == q) EmberAmber else StoneSurface,
                                    contentColor = if (settings.quality == q) ObsidianVoid else AgedPlaster
                                )
                            ) { Text(label) }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                SettingSwitch(Localization.ui("gyro_toggle", lang), settings.gyroEnabled) {
                    onUpdate(settings.copy(gyroEnabled = it))
                }
                if (settings.gyroEnabled) {
                    SettingSlider(Localization.ui("gyro_sens", lang), settings.gyroSensitivity, 0.3f..2.0f) {
                        onUpdate(settings.copy(gyroSensitivity = it))
                    }
                }
                SettingSwitch(Localization.ui("vibration", lang), settings.vibrationEnabled) {
                    onUpdate(settings.copy(vibrationEnabled = it))
                }
                SettingSwitch(Localization.ui("subtitles", lang), settings.subtitlesEnabled) {
                    onUpdate(settings.copy(subtitlesEnabled = it))
                }

                Spacer(Modifier.height(10.dp))
                Surface(color = StoneSurface, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = Localization.ui("voice_pack_note", lang),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MoonlightSlate,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("$label (${(value * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = AgedPlaster)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = EmberAmber, activeTrackColor = EmberAmber)
        )
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = AgedPlaster)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun PauseModal(
    lang: AppLanguage,
    onResume: () -> Unit,
    onSettings: () -> Unit,
    onSaveQuit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.82f))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.width(340.dp),
            color = CharcoalMist,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, EmberAmber.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(Localization.ui("pause", lang), style = MaterialTheme.typography.headlineMedium, color = LanternGold)
                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().testTag("resume_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmberAmber, contentColor = ObsidianVoid)
                ) { Text(Localization.ui("resume", lang)) }
                OutlinedButton(
                    onClick = onSettings,
                    modifier = Modifier.fillMaxWidth().testTag("pause_settings_button")
                ) { Text(Localization.ui("settings", lang)) }
                OutlinedButton(
                    onClick = onSaveQuit,
                    modifier = Modifier.fillMaxWidth().testTag("save_quit_button")
                ) { Text(Localization.ui("save_quit", lang)) }
            }
        }
    }
}

@Composable
fun EndingScreen(
    ending: EndingType,
    lang: AppLanguage,
    onPlayAgain: () -> Unit,
    onBackToTitle: () -> Unit
) {
    val ar = lang == AppLanguage.ARABIC
    val (title, body, accent) = when (ending) {
        EndingType.TRUTH_LIBERATION -> Triple(
            if (ar) "النهاية الحقيقية: فجر الحرية" else "True Ending: Dawn of Liberation",
            if (ar)
                "كشفت سر العائلة، وأعدت القلادة الفضية مع نقوش القبو الأربعة. تبدد الدخان الأسود، انفتح باب الدار على هواء الفجر البارد، وعادت إشارة الهاتف وأنت تغادر المقبرة بسلام."
            else
                "With the silver medallion and family photo restored, the binding curse shattered. Dawn broke over the quiet cemetery as you walked away alive.",
            LanternGold
        )
        EndingType.DESPERATE_ESCAPE -> Triple(
            if (ar) "النهاية الثانية: الهروب الناقص" else "Ending 2: Desperate Escape",
            if (ar)
                "نجوت بحياتك وركضت نحو الطريق الريفي تحت المطر، لكن الدار ما زالت مغلقة على أسرارها، والهمسات ما زالت تتبع خطواتك في الظلام..."
            else
                "You escaped onto the rural road in the storm, yet the house's dark secret remains unresolved, and distant whispers still echo behind you...",
            EmberAmber
        )
        EndingType.CURSED_TRAPPED -> Triple(
            if (ar) "النهاية المظلمة: أسير الدار" else "Dark Ending: Trapped Forever",
            if (ar)
                "لم تصمد أمام الخوف أو واجهت اللعنة دون أدلة كافية... انطفأ المصباح وتوقفت الساعة من جديد على الرابعة."
            else
                "Overwhelmed by fear without complete evidence, your flashlight died as the stopped clock struck four once more.",
            BloodCrimson
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .safeDrawingPadding()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.displayLarge, color = accent, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Text(body, style = MaterialTheme.typography.bodyLarge, color = AgedPlaster, textAlign = TextAlign.Center)
            Spacer(Modifier.height(26.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Button(
                    onClick = onPlayAgain,
                    colors = ButtonDefaults.buttonColors(containerColor = EmberAmber, contentColor = ObsidianVoid),
                    modifier = Modifier.testTag("ending_replay_button")
                ) {
                    Text(Localization.ui("new_game", lang))
                }
                OutlinedButton(
                    onClick = onBackToTitle,
                    modifier = Modifier.testTag("ending_title_button")
                ) {
                    Text(if (ar) "القائمة الرئيسية" else "Main Menu")
                }
            }
        }
    }
}
