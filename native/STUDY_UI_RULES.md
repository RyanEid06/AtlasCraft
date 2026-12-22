# AtlasCraft study-screen rules

Confirmed Dec 22, 2026. Apply these to new screens, shared components, and existing screens as they are touched.

1. **Study is not a button.** Guided study awards credit after the relevant content has been visible in the foreground long enough (currently five seconds). Skipping, leaving early, hidden answers, passive reference browsing, and practice do not award new study credit. Saving study never advances the lesson, starts practice, or awards quiz points. The learner chooses Next.
2. **Mark studied is search-only.** Show it only when the learner types a query and deliberately opens a single result in a study-capable category. A blank picker, map tap, reference link, or guided lesson is not a search. Label any proof screenshot taken from search so the exception is clear.
3. **One clear map layout.** The title comes first, then the map or photo, then 3D (left) and Facts (right) when the left action opens the interactive renderer. For a country the destination is Explore places. Place related actions side by side on one row below, or beside, their content. The search-only Mark studied belongs beside the title on the right, not on its own stacked button row. Keep the 48 dp touch area and allow labels to wrap for accessibility rather than clipping them. Omit an action when it has no real destination. Do not add zoom in, zoom out, fit/reset, projection toggles, or "Practice this item" to a focused 2D card. A full interactive map is not the same as a focused study preview.
4. **No Map options button on the main card.** A photo, wider extent, alternate terrain section, or legally necessary credit is valuable; a generic extra button visible everywhere is not. Put actual alternate views behind Similar shots in Facts, and show it only if there is a real alternative. Keep required attribution visible or directly accessible; use Map credits only where needed. Do not remove the underlying maps, photos, route, or legal credits.
5. **Keep exploration separate from practice.** No Quick challenge button in an expedition. The 3D screen is for viewing and moving around the place; practice lives in Practice or an intentional study/recall flow. Keep camera reset where it restores a rotatable 3D view, and preserve Back, data, assets and input. Never change terrain or models merely to remove a control.
6. **Facts should teach.** Use short bullets with useful verified details and the right units. Use one clearly highlighted Internet source link when applicable; do not turn the reading view into a list of references. Show required attribution and retain dated data as dated.
7. **Verification before calling a screen done.** Check what each visible control does and whether it belongs in that screen. Test a guided visit and typed lookup separately, check no extra main-card controls, and verify that alternate views, credits, 3D launch/orbit/return and exact navigation still work offline. Include actual Android emulator captures and label the entry path. Restore any emulator display settings after compact and large-text checks.

| Label | Use it only when it opens |
| --- | --- |
| **3D** | A real interactive 3D scene or regional terrain. |
| **Similar shots** | Real alternate views of the same subject: another photo, map extent, or terrain section. In the Facts action row, not in the study header. |
| **Explore places** | The country’s existing list of featured places. It does not imply a whole-country 3D model. |

A case that does not apply gets no button.

Reuse the same composable or state rule when behavior is identical. Shared actions, facts, source links, viewport checks, and timers belong in one implementation; subject rooms supply content, labels, and theme data rather than copying that logic.

Use a single thin, theme-colored divider beneath the shared app header. Render the place or study-topic name and short metadata as ordinary page text, not in a colored identity card. For a place, put category and region on the left (for example, Landmark · Lebanon) and the place name on the right, on one line when the text fits. Use the same type style on both sides, with a softer color for the category. Separate the identity block from the map or photo below with a thin theme-matched line and a little breathing room. Allow either side to wrap on compact or large-text displays; never shrink it to fit, clip it, or put it back in a colored card. Keep the shared heading semantics, the useful flag, and any justified action at the right. An interactive flashcard, a map/photo panel, and themed room artwork are content, not name-only cards. On a focused country search, its readable highlighted polygon is the selection: do not add a ring over it. Retain small-feature visibility and distinct quiz answer feedback.

The approved trails, level counters, subject themes, offline behavior, and stable route IDs remain intact. No claim of release readiness rests on a screenshot or on compilation alone.
