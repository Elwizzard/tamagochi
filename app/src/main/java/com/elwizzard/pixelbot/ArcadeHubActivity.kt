package com.elwizzard.pixelbot

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView

class ArcadeHubActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_arcade_hub)

        findViewById<View>(R.id.btn_arcade_back).setOnClickListener { finish() }

        findViewById<View>(R.id.btn_change_arcade_pet).setOnClickListener {
            val cur = WidgetPrefs.getArcadeMascot(this)
            WidgetPrefs.setArcadeMascot(this, MascotType.byIndex(cur.ordinal + 1))
            refreshHub()
        }

        fun openGame(game: ArcadeGameType) {
            val i = Intent(this, ArcadeGameActivity::class.java).apply {
                putExtra(ArcadeGameActivity.EXTRA_GAME_KEY, game.key)
            }
            startActivity(i)
        }

        findViewById<View>(R.id.card_game_runner).setOnClickListener { openGame(ArcadeGameType.RUNNER) }
        findViewById<View>(R.id.card_game_rain).setOnClickListener { openGame(ArcadeGameType.RAIN) }
        findViewById<View>(R.id.card_game_flappy).setOnClickListener { openGame(ArcadeGameType.FLAPPY) }
        findViewById<View>(R.id.card_game_simon).setOnClickListener { openGame(ArcadeGameType.SIMON) }
        findViewById<View>(R.id.card_game_snake).setOnClickListener { openGame(ArcadeGameType.SNAKE) }
    }

    override fun onResume() {
        super.onResume()
        refreshHub()
    }

    private fun refreshHub() {
        val mascot = WidgetPrefs.getArcadeMascot(this)
        val evo = WidgetPrefs.getGlobalEvolution(this)
        val acc = WidgetPrefs.getGlobalAccessory(this)
        val xp = WidgetPrefs.getXp(this)
        val lvl = WidgetPrefs.getLevel(this)
        val medals = WidgetPrefs.countArcadeMedals(this)

        findViewById<TextView>(R.id.arcade_player_name).text = "Jugador: ${mascot.effectiveName(this)}"
        findViewById<TextView>(R.id.arcade_xp_medals).text = "Nivel $lvl · $xp XP · 🏅 $medals/5 medallas"
        findViewById<ImageView>(R.id.arcade_player_img).setImageBitmap(
            SpriteComposer.renderSinglePreview(this, mascot, SkinType.STICKER, evo, acc, "idle_up", 160)
        )

        fun setBest(viewId: Int, g: ArcadeGameType) {
            val best = WidgetPrefs.getArcadeBest(this, g)
            val medal = g.medalFor(best)
            findViewById<TextView>(viewId).text = "Récord: $best  ·  $medal"
        }
        setBest(R.id.best_runner_text, ArcadeGameType.RUNNER)
        setBest(R.id.best_rain_text, ArcadeGameType.RAIN)
        setBest(R.id.best_flappy_text, ArcadeGameType.FLAPPY)
        setBest(R.id.best_simon_text, ArcadeGameType.SIMON)
        setBest(R.id.best_snake_text, ArcadeGameType.SNAKE)
    }
}
