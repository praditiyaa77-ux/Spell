# Video dataset notes

The 12 PNG files in `app/src/main/assets/spell_templates/` were cropped from the user-provided gameplay recording's Battle Spell selection screen.

They are selection-menu icon references only. They are NOT labeled examples of enemy spell casts, and should not be treated as proof that an enemy has just used a spell. The supplied clips do not provide clear labeled cast examples for all 12 spells.

The current template detector is an experimental starting point. Before claiming automatic enemy-cast detection, collect labeled gameplay clips for each spell, annotate cast timestamps and screen regions, and test false positives against hero skills, allied spells, UI effects, and the player's own spell.
