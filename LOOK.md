# LOOK

The owner's answer to the look question: **"As my fmx app look"**. Not one of the
three drawn options: the Android app wears the desktop FMX's own icon and theme,
adapted to a phone. Everything below is read from the desktop source, not copied
by eye, and every value names where it comes from.

Sources, desktop FMX at `ea90faa` (github.com/sudo-py-dev/fmx):

- `src/theme.rs`: the palette (`LIGHT`, `DARK`), the type sizes, radii, spacing and motion.
- `src/art.rs`: the tool and category colours (`hue`) and glyphs (`glyph`).
- `xtask/src/icons.rs` and `packaging/icons/fmx-*.png`: the app icon.
- `assets/screenshot.png`, `assets/screenshot-dark.png`, `assets/screenshot-editor.png`: how the desktop looks today.
- `assets/fonts/Phosphor-Fill.ttf` and `Phosphor.ttf`: the icon font, MIT.

The phone screens drawn from this are `/downloads/fmx-look2/phone-home-light.png`,
`phone-working-light.png`, `phone-home-dark.png` and `phone-working-dark.png`. They
are shown to the owner before Task 11 builds them.

## The icon

The desktop icon itself, unchanged: a blue `#3B82F6` rounded square, 6% padding
inside its square, corner radius 24% of the side, a white Phosphor "film slate"
glyph at 58% of the em, and a 22/255 white highlight over the top half.

For Android the same construction becomes an adaptive icon: the background layer
is `#3B82F6`, the foreground is the white glyph inside the 66 dp safe circle, so
the launcher's own mask (circle, squircle, rounded square) never cuts it. The
drawn PNGs in `packaging/icons/` are used as the legacy `mipmap` fallback.

## Colours

Light and dark are the desktop's own two palettes, not new ones.

| Token | Light | Dark |
|---|---|---|
| `accent` | `#3584E4` | `#3584E4` |
| `accentHover` / `accentPressed` | `#4992E9` / `#2A70C7` | `#4992E9` / `#2A70C7` |
| `onAccent` | `#FFFFFF` | `#FFFFFF` |
| `panel` (screen background) | `#FAFAFB` | `#222226` |
| `surface` (cards) | `#FFFFFF` | `#36363A` |
| `sidebar` | `#EBEBED` | `#2E2E32` |
| `sunken` (track, fields) | `#F0F0F2` | `#1D1D20` |
| `control` (secondary button) | `#E6E6E8` | `#3E3E42` |
| `controlHover` / `controlPressed` | `#DCDCDE` / `#C8C8CB` | `#4A4A4E` / `#5E5E62` |
| `border` | `#DEDEE0` | `#444448` |
| `text` | `#2E2E32` | `#FFFFFF` |
| `textWeak` | `#606065` | `#ACACB0` |
| `success` / `warning` / `danger` | `#1B8553` / `#9C6E03` / `#C01C28` | `#57E389` / `#F8E45C` / `#FF7B63` |

Tool colours, from `art.rs`: blue `#3B82F6`, indigo `#6366F1`, violet `#8B5CF6`,
pink `#EC4899`, rose `#F43F5E`, red `#EF4444`, orange `#F97316`, amber `#F59E0B`,
green `#22C55E`, emerald `#10B981`, teal `#14B8A6`, cyan `#06B6D4`, sky `#0EA5E9`,
slate `#64748B`. A tool keeps its desktop colour: MP4 blue, MP3 pink, Smaller teal,
MKV violet, MOV slate, AVI orange.

## Type

The desktop's sizes, in sp, on the phone's own Roboto instead of the desktop's
Ubuntu: heading 21, body 15, button 15, small 12, mono 13.5. No weight heavier
than medium; the desktop uses one regular weight throughout and separates
things by size and colour, not by bold.

## Shapes and spacing

- Corner radius: 6 for buttons, fields and rows; 12 for cards and lists; 14 for
  sheets and dialogs.
- Button height 48 (the desktop's 32 is a mouse size; 48 is the finger size the
  plan asks for, and every control is at least 48 dp).
- Spacing 8 inside a group, 12 between groups, 20 at the screen edges.
- A tool tile is a rounded square with radius 24% of its side, white glyph at
  58% of it: the same recipe as the app icon, at 40 dp in a list row and 32 dp
  in a small row.
- Cards are `surface` with a 1 px `border`, no shadow: flat, as in Adwaita.
- The one filled accent button on a screen is the main action; everything else
  is `control` or plain text in the accent colour.

## Motion

Hover and press 200 ms, a value such as progress 350 ms, a page fading in 300 ms,
a tool page sliding 200 ms. Reduce-motion (Android's "remove animations") sets
all of them to zero, as the desktop does.

## The conversion view

The desktop's queue row, made big for a phone: the tool's coloured tile, the file
name, the tool and its setting, a progress bar on `sunken` with an `accent` fill,
the percent at 21 sp, the time left in `textWeak`, and the size before and after
under it. `progress` alone drives it; `null` shows "Working" and no number. The
bar is its own pale track so it can never be mistaken for the filled part.

## The six screens

1. **Home**: the icon and `fmx` at the top with the gear, one line under it saying
   what the app does, **Pick files** (filled) and **Paste link** (quiet) side by
   side, the category row with the desktop's counts, the tool tiles two across in
   the desktop's coloured squares, and **Recent** as one compact card with Share.
   No queue bar: that belongs to the Working screen, where there is work.
2. **Choose**: the files, then the tool groups as cards of coloured tiles, the
   way the desktop's Video page is a grid of tiles.
3. **Options**: rows, **More** for the rest, the main button at the bottom.
4. **Working**: as drawn above.
5. **Done**: size before and after, **Share**, **Open**, **Convert more**.
6. **Settings**: the list, each row a `surface` card with the icon in `textWeak`.

## Not taken from the desktop

The desktop's sidebar, its window chrome and its 3-column grid: a phone has no
room for them. The desktop's star favourites and the bottom hint line stay out
until the plan asks for them.
