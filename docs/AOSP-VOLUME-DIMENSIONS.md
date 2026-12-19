# AOSP 17 volume panel dimensions (source-verified)

These are copied from the `ref/aosp` resources in this workspace. Do not
change them without checking the same source again.

## Compact vertical volume dialog

Source: `ref/aosp/res/layout/volume_dialog.xml`,
`ref/aosp/res/values/dimens.xml`,
`ref/aosp/res/drawable/volume_ringer_item_bg.xml`,
`ref/aosp/res/layout/volume_ringer_button.xml`.

| Item | AOSP value |
| --- | --- |
| Dialog window min width | 176dp |
| Dialog window margin at end | 12dp |
| Capsule background width | 60dp |
| Capsule background corner radius | 30dp |
| Capsule background top margin | -28dp |
| Capsule background end margin | -6dp |
| Slider width | 52dp |
| Slider max height | 254dp |
| Slider vertical margin | 124dp |
| Ringer button size | 48dp |
| Ringer item background inset (vertical) | 4dp |
| Ringer visual button size (vertical) | 40dp |
| Ringer unselected corner radius | 12dp |
| Ringer selected corner radius | 20dp |
| Ringer drawer background corner radius | 30dp |
| Ringer drawer background margin | 6dp |
| Ringer drawer button spacing/components | 4dp |
| Ringer drawer background end | same edge as capsule background (window margin 12dp) |
| Ringer buttons relative to capsule background | right edge 6dp inset from background, plus button drawable inset |
| Landscape ringer drawer height | 60dp |
| Landscape ringer drawer width (open) | 48dp * 3 + 6dp * 2 = 156dp |
| Landscape ringer drawer bottom | slider top + 2dp (top-section bottom at sliderTop-4dp with negative 6dp margin) |
| Landscape ringer drawer top | slider top - 58dp (60dp tall) |
| Ringer drawer background radius | 30dp when outermost mode selected; 12dp when an inner mode is selected |

The **horizontal** compact dialog is gated by
`VolumeDialogRingerDrawerViewModel.isVolumeDialogVertical =
!expandedAudioTileDetailsFeatureInteractor.isEnabled()`; it is not selected
just because the screen is in landscape. The ordinary (vertical) layout uses
the 4dp-inset ringer drawable; the separate horizontal feature-flag UI uses
`volume_ringer_item_bg_horizontal` with an 8dp inset.

## Full volume panel

| Item | AOSP value |
| --- | --- |
| Bottom sheet corner radius | 28dp |
| Content horizontal padding | 24dp |
| Content top padding | 24dp |
| Content bottom padding | 20dp |
| Max sheet width | 800dp |
| Blur radius | 34dp |
| Blur backing role | surfaceEffect1 (neutral tone 98 light / 6 dark, alpha 0.54) |
| Background dim | 0.6 |

## Current implementation caveat

The app intentionally uses the vertical compact layout above. Before changing
ringer geometry, update the matching values in `VolumeCapsule.kt` and keep this
file in sync. The old 48dp-visible ringer change was wrong: the 48dp button
contains a 4dp inset drawable, so its visible background is 40dp.
