package com.elwizzard.pixelbot

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast

class WardrobeActivity : Activity() {

    private var previewMascotIdx = 0
    private var selectedEvo = EvolutionStage.NORMAL
    private var selectedAcc = AccessoryType.NONE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_wardrobe)

        selectedEvo = WidgetPrefs.getGlobalEvolution(this)
        selectedAcc = WidgetPrefs.getGlobalAccessory(this)

        findViewById<View>(R.id.btn_wardrobe_back).setOnClickListener { finish() }

        findViewById<View>(R.id.btn_wardrobe_preview_mascot).setOnClickListener {
            previewMascotIdx = (previewMascotIdx + 1) % MascotType.entries.size
            refreshUi()
        }

        findViewById<View>(R.id.btn_toggle_sandbox).setOnClickListener {
            val next = !WidgetPrefs.isSandboxUnlocked(this)
            WidgetPrefs.setSandboxUnlocked(this, next)
            refreshUi()
        }

        val evoPills = mapOf(
            R.id.pill_evo_egg to EvolutionStage.EGG,
            R.id.pill_evo_baby to EvolutionStage.BABY,
            R.id.pill_evo_normal to EvolutionStage.NORMAL,
            R.id.pill_evo_gold to EvolutionStage.GOLDEN
        )
        evoPills.forEach { (id, stage) ->
            findViewById<View>(id).setOnClickListener {
                if (canUse(stage.requiredXp)) {
                    selectedEvo = stage
                    refreshUi()
                } else {
                    Toast.makeText(this, "Necesitas ${stage.requiredXp} XP (o activa Modo Libre arriba)", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val accPills = mapOf(
            R.id.pill_acc_none to AccessoryType.NONE,
            R.id.pill_acc_glasses to AccessoryType.GLASSES,
            R.id.pill_acc_headphones to AccessoryType.HEADPHONES,
            R.id.pill_acc_cap to AccessoryType.CAP,
            R.id.pill_acc_crown to AccessoryType.CROWN,
            R.id.pill_acc_aura to AccessoryType.AURA
        )
        accPills.forEach { (id, acc) ->
            findViewById<View>(id).setOnClickListener {
                if (canUse(acc.requiredXp)) {
                    selectedAcc = acc
                    refreshUi()
                } else {
                    Toast.makeText(this, "Se desbloquea con ${acc.requiredXp} XP (o activa Modo Libre arriba)", Toast.LENGTH_SHORT).show()
                }
            }
        }

        findViewById<View>(R.id.btn_apply_wardrobe).setOnClickListener {
            WidgetPrefs.setGlobalEvolution(this, selectedEvo)
            WidgetPrefs.setGlobalAccessory(this, selectedAcc)
            WidgetRenderHelper.updateAllActiveWidgets(this)
            Toast.makeText(this, "¡Estilo aplicado a tus widgets!", Toast.LENGTH_SHORT).show()
            finish()
        }

        refreshUi()
    }

    private fun canUse(requiredXp: Int): Boolean =
        WidgetPrefs.isSandboxUnlocked(this) || WidgetPrefs.getXp(this) >= requiredXp

    private fun refreshUi() {
        val xp = WidgetPrefs.getXp(this)
        val lvl = WidgetPrefs.getLevel(this)
        val sandbox = WidgetPrefs.isSandboxUnlocked(this)
        val mascot = MascotType.byIndex(previewMascotIdx)

        findViewById<TextView>(R.id.wardrobe_status_text).text =
            "Nivel $lvl · $xp XP · ${selectedEvo.label} + ${selectedAcc.label}"
        findViewById<TextView>(R.id.btn_wardrobe_preview_mascot).text =
            "Probar en: ${mascot.effectiveName(this)} ↻"
        findViewById<TextView>(R.id.btn_toggle_sandbox).text =
            if (sandbox) "🔓 Desbloquear todo ahora (Modo Libre): ON"
            else "🔒 Desbloquear todo ahora (Modo Libre): OFF"
        findViewById<View>(R.id.btn_toggle_sandbox).setBackgroundResource(
            if (sandbox) R.drawable.bg_btn_green else R.drawable.bg_pill_idle
        )

        val preview = SpriteComposer.renderSinglePreview(
            this, mascot, SkinType.STICKER, selectedEvo, selectedAcc, "idle_up", 192
        )
        findViewById<ImageView>(R.id.wardrobe_preview_img).setImageBitmap(preview)

        fun mark(id: Int, active: Boolean) {
            findViewById<View>(id).setBackgroundResource(if (active) R.drawable.bg_pill_selected else R.drawable.bg_pill_idle)
        }
        mark(R.id.pill_evo_egg, selectedEvo == EvolutionStage.EGG)
        mark(R.id.pill_evo_baby, selectedEvo == EvolutionStage.BABY)
        mark(R.id.pill_evo_normal, selectedEvo == EvolutionStage.NORMAL)
        mark(R.id.pill_evo_gold, selectedEvo == EvolutionStage.GOLDEN)

        mark(R.id.pill_acc_none, selectedAcc == AccessoryType.NONE)
        mark(R.id.pill_acc_glasses, selectedAcc == AccessoryType.GLASSES)
        mark(R.id.pill_acc_headphones, selectedAcc == AccessoryType.HEADPHONES)
        mark(R.id.pill_acc_cap, selectedAcc == AccessoryType.CAP)
        mark(R.id.pill_acc_crown, selectedAcc == AccessoryType.CROWN)
        mark(R.id.pill_acc_aura, selectedAcc == AccessoryType.AURA)
    }
}
