# Clean tool interfaces checklist (local only, base 0.0.7 parity, no APK yet)

Rule for every tool: one main choice in one card, secondary settings behind
More options (collapsed), values in a clear pill, Convert reason pinned above
the button, plain EN/HE labels, same tokens/icons/spacing everywhere.

## Shared screen
- [x] Tool tile + tool name heading (was weak small text under generic Options)
- [x] Primary rows grouped in ONE card with hairline dividers (was a card per row)
- [x] More options expand card, chevron rotates, collapsed by default
- [x] Validation/problem line pinned above Convert, never below the fold
- [x] Slider value in sunken pill at body size (was weak small text)
- [x] Toggle rows get the same accent icon as other rows
- [x] Fields two per row (four across squeezed labels at 320dp/200%)
- [x] No-option tools keep the single quiet card

## Per tool (primary / behind More options)
- [x] Trim/Cut: start+end side by side in one range card, hint, Fast cut / quality+size when exact
- [x] Speed: slider + value pill / quality. No-op 1x blocked with reason
- [x] Crop: shape chips first, exact numbers second / quality
- [x] Rotate: turn chips + Mirror / quality. No-op blocked (existing)
- [x] AddSubtitles: pick file only, chosen name shown, blocked until picked
- [x] EditTags: title/artist/album / save-as, cover, remove cover. Empty tags blocked
- [x] Split: by parts-or-seconds + one slider (staged, only the chosen slider shows)
- [x] Volume: one slider. 0 dB blocked. Fade: in+out sliders one card, both 0 blocked
- [x] Effects (Denoise/Sharpen/AudioDenoise/Karaoke): one strength slider. Karaoke 0% blocked
- [x] TrimSilence: level + length sliders one card
- [x] ExtractFrames: mode + interval/times staged / picture kind
- [x] Slideshow: seconds slider / transition chips, transition seconds, quality
- [x] VideoMix: layout / quality+size. JoinVideo: quality / size. AudioMix: quality
- [x] JoinAudio: save-as format / quality
- [x] JoinImages: layout / size, gap, shape, fill-crop (these had NO interface before)
- [x] ThumbnailSheet: columns+rows sliders (was 16 chips) / picture width (new)
- [x] WaveformVideo: spectrum toggle. Delogo: area fields / quality
- [x] Compress: target size slider / size
- [x] Video formats: quality / size+encoder. Audio formats + devices: quality only
- [x] Image formats: longest side / black-and-white, turn
- [x] No-option tools (RemoveAudio, Mux, Normalize, Repair, Reverse, Stabilize,
      ExtractSubtitles, RemoveImageMetadata): quiet nothing-to-set card, Convert ready

## Strings
- [x] New EN+HE: More/Fewer options, Keep from, Change something first,
      collage size/gap/shape/crop, picture width. Parity exact except app_name

## Proof
- [x] Replica qa/replica-clean-interfaces.png inspected: Trim light, Speed dark,
      EditTags Hebrew RTL dark, Crop narrow, Slideshow 200%. Fixed from replica:
      crop fields 2-per-row, slideshow transitions moved behind More options
- [x] check.sh fast ALL GOOD; brace/paren scan balanced; files under 300 lines
- [ ] Gradle compile NOT proven this pass: daemon loopback refused in sandbox
      (same blocker as before). Compile must pass at APK wrap
- [ ] Device look/press/expand not verified; needs his phone
