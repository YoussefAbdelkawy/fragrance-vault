# Fragrance Vault design rules

These rules are permanent. Every new screen and every change to an existing one follows them. To break a rule, change it here first, then change the code.

All of the values below live in `ui/theme/Theme.kt`. Screens use theme tokens (`MaterialTheme.colorScheme`, `MaterialTheme.typography`, `MaterialTheme.shapes`, `Spacing`) and never use raw colours, font sizes or arbitrary dp values.

## Sources

The rules draw on:

- Material 3 (Google): colour roles, type scale, shape scale, touch targets and motion tokens
- Dieter Rams, "Ten principles for good design": as little design as possible, honest, unobtrusive
- Refactoring UI (Adam Wathan and Steve Schoger): hierarchy through weight and colour rather than size alone, spacing scales, fewer borders
- Laws of UX (Jon Yablonski): Fitts, Hick, Miller, Jakob
- WCAG 2.2 AA: contrast and target size
- Dark-theme practice from Apple's Human Interface Guidelines and Material: elevation through lighter surfaces, never pure black or pure white

## 1. Character

Quiet luxury, like a well-lit perfume counter at night: dark, warm, precise. The bottles and their names are the content, and the interface stays out of their way.

- One accent colour: gold. It marks what matters most on a screen, such as the primary action, the selected state or a key number. If everything is gold, nothing is.
- Serif type for display text (names, headings, big numbers). Sans-serif for everything you read or tap.
- No gradients on surfaces, no glass or blur effects, no drop shadows, no emojis in the UI, no illustrations in empty states.

## 2. Colour

| Role | Token | Value | Use |
|---|---|---|---|
| Base | `background`, `surface` | #111111 | Screen background |
| Raised | `surfaceContainer` | #1A1A1A | Cards, list groups |
| Raised high | `surfaceContainerHigh` | #242424 | Chips, nested cards, text fields |
| Overlay | `surfaceContainerHighest` | #2E2E2E | Sheets, dialogs, menus |
| Accent | `primary` | #C9A96E | Primary actions, selection, key figures |
| On accent | `onPrimary` | #111111 | Text on gold |
| Accent container | `primaryContainer` | #3A3122 | Tonal buttons, selected chips |
| On accent container | `onPrimaryContainer` | #EAD9B5 | Text on the container |
| Text | `onSurface` | #F2EEE7 | Titles and body (warm off-white, never #FFFFFF) |
| Secondary text | `onSurfaceVariant` | #9A958C | Captions, metadata, inactive icons |
| Control outline | `outline` | #7A766F | Text field and outlined button borders (3:1 or more on every surface) |
| Divider | `outlineVariant` | #2A2A2A | Hairline dividers only |
| Error | `error` | #E57373 | Errors and destructive actions |

Rules:

- Show elevation with a lighter surface, never with a shadow. Each level is a visible step lighter than the one beneath it.
- Text contrast is 4.5:1 or more against its surface. Icons and control borders are 3:1 or more. The current pairs measure: gold on base 8.4:1, secondary text on raised high 5.2:1, outline on raised high 3.4:1.
- Use about 60% base, 30% raised surfaces and 10% gold.
- Status colours (error, success, warning) carry a meaning and appear only with that meaning. Wishlist priority uses them: high is error red, medium is gold, low is secondary text.
- Separate content with space or a surface change first. Use a divider only inside a list.

## 3. Typography

| Style | Font | Size / line | Use |
|---|---|---|---|
| displaySmall | Playfair Display | 36 / 44 | Large figures, such as stats |
| headlineMedium | Playfair Display | 28 / 36 | Screen titles |
| headlineSmall | Playfair Display | 24 / 32 | Fragrance name on the detail page |
| titleLarge | Playfair Display | 22 / 28 | Section titles, dialog titles |
| titleMedium | System sans, medium | 16 / 24 | Card titles, list item names |
| bodyLarge | System sans | 16 / 24 | Main reading text |
| bodyMedium | System sans | 14 / 20 | Secondary text |
| bodySmall | System sans | 12 / 16 | Metadata |
| labelLarge | System sans, medium | 14 / 20 | Buttons |
| labelSmall | System sans, medium, +1.2 tracking, uppercase | 11 / 16 | Section labels |

Rules:

- No more than three type sizes in one card, and no more than two weights.
- Build hierarchy with colour first (onSurface against onSurfaceVariant) and weight second. Change size only for a real change in level.
- Brand names appear in secondary text beneath the fragrance name, never in gold.
- Body text never goes below 12sp. Don't fix heights on text containers, so larger system font sizes still fit.

## 4. Spacing and layout

Everything sits on a 4dp grid. Use the `Spacing` tokens:

| Token | dp | Use |
|---|---|---|
| `xxs` | 2 | Hairline gaps (icon to badge) |
| `xs` | 4 | Text to its own caption |
| `sm` | 8 | Between related items, chip gaps |
| `md` | 12 | Inside compact cards, between list rows |
| `lg` | 16 | Screen edge margin, card padding, between cards |
| `xl` | 24 | Between sections |
| `xxl` | 32 | Large breaks, empty-state padding |

Rules:

- Screen edge margin is 16dp everywhere.
- Related things sit closer together than unrelated things (proximity). The space inside a card is smaller than the space between cards.
- Lists use `LazyColumn` with `contentPadding`, not padding on the parent, so items scroll under the bars.
- Respect system insets: screens inside the bottom bar handle the status bar, and pushed screens use a `TopAppBar`.

## 5. Shape

| Token | Radius | Use |
|---|---|---|
| `extraSmall` | 4dp | Progress bars, small tags |
| `small` | 8dp | Chips, small thumbnails, inline tags |
| `medium` | 12dp | Cards, text fields, list thumbnails |
| `large` | 16dp | Feature cards (Today, passport), images on the detail page |
| `extraLarge` | 28dp | Bottom sheets, dialogs |
| Full | 50% | Buttons, avatars, FABs |

A child's corner radius is never larger than its parent's.

## 6. Components

- Buttons: one filled gold button per screen at most, for the main action. Secondary actions use tonal or outlined buttons, and tertiary actions use text buttons. Height is 48dp or more.
- Touch targets are at least 48 x 48dp, including icon buttons and chips (Fitts). Keep the main actions within thumb reach: bottom bar, FAB or the bottom of a sheet.
- Lists: image (44dp in compact lists, 56dp in feature rows), name in titleMedium, brand in bodySmall with secondary colour, and trailing actions on the right.
- Chips: use filter chips for filters and assist chips for actions. A row has no more than 7 chips before it scrolls (Hick, Miller).
- Bottom sheets carry quick, contextual choices. A full screen is for anything with more than about five fields.
- Destructive actions name what will be lost ("Remove from shelf", "Sign out and lose data") and either confirm first or offer Undo in a snackbar.

## 7. Writing

- Buttons start with a verb and say what happens: "Add to shelf", "Save note", "Create account". Never "OK", "Submit" or "Yes".
- Write in plain, warm sentences in the second person. No exclamation marks, no jargon, no emojis.
- Errors say what happened and what to do next, and never blame the user: "Couldn't save the note. Check your connection and try again."
- An empty state says what will appear there and gives one action to fill it.
- Use sentence case everywhere except section labels, which use uppercase small labels.

## 8. Feedback and states

- Under 100ms: show nothing. Up to about 1s: an inline spinner in the control. Longer: a skeleton or a centred loading state.
- Every list has a loading state, an empty state and an error state.
- Confirm an action with a snackbar. Use a dialog only when the user must decide before continuing.
- Success moments (moving a wishlist item to the shelf, earning a badge) can celebrate once. They never block the user.

## 9. Motion

| Token | Duration | Use |
|---|---|---|
| Short | 150ms | Colour and opacity changes, small toggles |
| Medium | 250ms | Expanding cards, chip selection, tab content |
| Long | 400ms | Screen transitions, sheets |

- Use emphasized easing for things that enter and standard easing for things that leave.
- Animate only opacity, scale, translation and colour. Never animate layout size so that it pushes content around.
- With the system's remove-animations setting on, transitions become instant or fade only, and celebrations are skipped.

## 10. Accessibility

- Every icon that does something has a content description. Decorative images use `contentDescription = null`.
- Never use colour alone to show meaning. Priority also has a label, and an earned badge also has an icon change.
- Screens must work at 200% font scale and with TalkBack. Group a list row's content into one focusable item.
- Respect the system's remove-animations setting.

## Checklist for every UI change

1. Only theme tokens: no raw colours, sizes or off-grid dp values
2. Gold is used for one thing on the screen
3. Contrast and 48dp targets checked
4. Loading, empty and error states exist
5. Button labels start with verbs and errors explain recovery
6. Works at large font sizes and with TalkBack
7. Screenshot tests updated and the new screenshots reviewed (CI uploads them as the `screenshots` artifact)
