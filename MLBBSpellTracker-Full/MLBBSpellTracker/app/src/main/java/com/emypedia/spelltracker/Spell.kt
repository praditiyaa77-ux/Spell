package com.emypedia.spelltracker

data class Spell(val name: String, val cooldown: Int, val symbol: String)

object SpellCatalog {
    // Base values are editable in-app in a later balancing screen; verify against the live game patch.
    val all = listOf(
        Spell("Execute", 90, "☠"), Spell("Retribution", 35, "⚔"),
        Spell("Inspire", 75, "✦"), Spell("Sprint", 100, "➤"),
        Spell("Revitalize", 100, "✚"), Spell("Aegis", 90, "⬡"),
        Spell("Petrify", 90, "◆"), Spell("Purify", 90, "✧"),
        Spell("Flameshot", 50, "火"), Spell("Flicker", 120, "⚡"),
        Spell("Arrival", 75, "◎"), Spell("Vengeance", 75, "⛨")
    )
}
