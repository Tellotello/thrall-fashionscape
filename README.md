# Thrall Fashionscape

Get some drip for your thrall! **Cosmetic only.** Dress your own Arceuus thrall in any gear. Only you see it, and
your thrall's damage, accuracy and speed are unchanged.

![The zombified, skeletal and ghostly thralls in their Max outfits](docs/thralls.png)

- Your zombified, skeletal and ghostly thralls each get their own outfit: head, cape, neck, weapon and shield.
- The thrall keeps its own body. The gear is fitted onto it and moves with it as it walks and attacks.
- Presets for each thrall type: **Max** (best-in-slot gear), **Mid** and **None**. Change any slot to make your own.
- Any wearable item can be chosen, whether you own it or not.
- **Cosmetic specs:** now and then (25% of attacks by default) one of your thrall's normal attacks shows its spec
  weapon and that weapon's special attack look, such as the dragon claws flash or the zaryte crossbow's purple bolt
  in place of the thrall's arrow. The hit is still the thrall's normal hit. Set the chance to 0 to turn it off.
- **Signature spells:** pick one in the side panel, such as Vengeance or Ward of Arceuus, and now and then (10% of
  attacks by default) your thrall shows its casting look. None is picked until you choose one. No spell is cast.
- **Spellbook Swap:** now and then (10% of attacks by default) your thrall casts Spellbook Swap right after an
  attack lands. It fits between two attacks, so it never takes an attack's place.
- Effects only appear on your thrall and its shots, never on what it attacks. Hitsplats, the special attack bar and
  sounds are never touched.

## In action

**Walking.** The gear moves with the thrall, and weapons stay steady instead of flailing with its arms.

![The three dressed thralls walking](docs/walk.webp)

**Attacking.** Each thrall swings, shoots or casts with its new weapon.

![The three dressed thralls attacking](docs/attack.webp)

**Spellbook Swap.** After an attack lands, the thrall can cast Spellbook Swap before its next attack. It happens
after every attack here, but by default only on 10% of attacks.

![The three dressed thralls casting Spellbook Swap between attacks](docs/swap.webp)

These pictures are rendered from the game's own models.

## How to use

1. Open the **Thrall Fashionscape** side panel (the coat hanger icon). It opens by itself the first time you log in
   with the plugin on.
2. Pick **Melee**, **Ranged** or **Magic** for your zombified, skeletal or ghostly thrall.
3. Choose a preset, or click a slot and search for an item to wear there.
4. Summon your thrall.

## Works with other plugins

- **Pet Thralls:** when Pet Thralls shows your thrall as a pet, this plugin steps aside for that thrall.
- **Entity Hider:** when it hides thralls, this plugin doesn't draw yours.
- Only the standard thralls are dressed. The imp look (impish whistle) and the Deadman looks are left as they are.

## Notes

- Like Entity Hider, the plugin hides the real thrall and draws the dressed one in its place, so you can't click
  your thrall while it is dressed.
- Item looks are read from the game's own files on your computer. Nothing is downloaded and nothing is sent anywhere.

## License

BSD 2-Clause. The item and graphic decoders are adapted from RuneLite's cache module (BSD 2-Clause, Copyright (c)
2016-2017, Adam).
