# Design System

Use this file for Figma-to-XML design tokens, resource naming, and UI consistency.

## Principle

Figma defines visual intent. Android resources define implementation. Repeated visual values must become reusable resources instead of duplicated raw values in layouts.

## Token Sources

Inspect Figma for:

- Color styles and variables.
- Typography styles.
- Spacing scale.
- Corner radius.
- Stroke widths.
- Elevation/shadow intent.
- Component variants and states.

If Figma has no named token, create a semantic Android resource name based on purpose, not raw value.

## Colors

Put reusable colors in `app/src/main/res/values/colors.xml`.

Use semantic names:

```xml
<color name="color_primary">#3B82F6</color>
<color name="color_surface">#FFFFFF</color>
<color name="color_text_primary">#111827</color>
<color name="color_text_secondary">#6B7280</color>
<color name="color_error">#EF4444</color>
```

Rules:

- Do not duplicate raw hex values across XML files.
- Do not name colors by appearance only, such as `blue_1`, unless the project already uses that scale.
- Use alpha resources or drawable selectors for state changes when repeated.
- Check contrast for important text, buttons, and form errors.

## Typography

Put reusable text styles in styles/themes resources.

Prefer style names like:

```text
TextAppearance.App.Title
TextAppearance.App.Body
TextAppearance.App.Caption
TextAppearance.App.Button
```

Rules:

- Use `sp` for text size.
- Keep user-visible text in `strings.xml`.
- Do not hard-code Figma sample copy in XML.
- Define line height, font family, text color, and text size consistently.
- Check long text and localization expansion before handoff.

## Spacing And Dimensions

Put repeated dimensions in `dimens.xml`.

Recommended scale:

```xml
<dimen name="space_4">4dp</dimen>
<dimen name="space_8">8dp</dimen>
<dimen name="space_12">12dp</dimen>
<dimen name="space_16">16dp</dimen>
<dimen name="space_24">24dp</dimen>
<dimen name="space_32">32dp</dimen>
```

Rules:

- Use `dp` for spacing and size.
- Prefer start/end over left/right.
- Do not create a new dimension for a one-off value unless it clarifies intent.
- Preserve rhythm from Figma while allowing responsive Android layout.

## Corners, Strokes, And Backgrounds

Use XML drawables for simple shapes:

```xml
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="@color/color_surface" />
    <corners android:radius="@dimen/radius_12" />
    <stroke
        android:width="@dimen/stroke_1"
        android:color="@color/color_border" />
</shape>
```

Rules:

- Name backgrounds by purpose: `bg_primary_button`, `bg_language_selected`.
- Use selectors for pressed, selected, disabled, and focused states.
- Do not export raster images for simple rounded rectangles, strokes, or gradients.

## Components

Repeated Figma components should become:

- A style when only visual attributes repeat.
- A reusable layout include when structure repeats.
- A custom View only when layout/style cannot express the behavior cleanly.
- A RecyclerView item layout when data repeats in a list.

## Figma Handoff Checklist

Before implementing:

- Identify the exact frame and state.
- List required colors, type styles, dimensions, radii, and assets.
- Map repeated visual values to Android resources.
- Decide which values are one-off and which become tokens.

Before handoff:

- No duplicated raw colors across new layouts.
- User-visible text is in resources.
- Repeated spacing uses dimensions.
- Simple shapes are XML drawables.
- Components have selected, disabled, pressed, and error states when relevant.
