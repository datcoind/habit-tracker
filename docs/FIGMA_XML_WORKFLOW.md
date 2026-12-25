# Figma To Android XML Workflow

Use this file whenever a task references Figma, design handoff, visual implementation, UI matching, screen building, or component styling.

## Principle

Figma is the design source. Android XML/ViewBinding is the implementation technology.

Do not generate Jetpack Compose from Figma for this project unless the user explicitly changes the UI direction. Do not copy CSS, iOS, or Figma-generated code directly into Android. Translate the design into native Android resources, XML layouts, styles, drawables, and ViewBinding code.

## Required Inputs

Before implementing a Figma design, collect or inspect:

- Figma file or frame link.
- Target screen or component name.
- Ready-for-development frame or approved design state.
- Light/dark mode requirement if present.
- Screen states: loading, empty, error, success, disabled, selected, pressed.
- Breakpoint or device target if the design includes multiple frames.
- Exportable assets and icon names.
- Typography, color, spacing, radius, elevation, and component variants.

If the design is missing a critical state, implement the safe default using existing project conventions and mention the assumption in the handoff.

## Official References

- Figma Dev Mode: https://help.figma.com/hc/en-us/articles/15023124644247-Guide-to-Dev-Mode
- Figma inspecting: https://help.figma.com/hc/en-us/articles/22012921621015-Guide-
- Android Views layouts: https://developer.android.com/develop/ui/views/layout/declaring-layout
- Responsive/adaptive Views: https://developer.android.com/develop/ui/views/layout/responsive-adaptive-design-with-views
- ConstraintLayout: https://developer.android.com/develop/ui/views/layout/constraint-layout

Check these sources when the task depends on current Figma inspection behavior or current Android View/layout recommendations.

## Translation Rules

### Frames To Screens

- Figma screen frame -> Fragment XML plus `BaseFragment<Binding>`.
- Full app container frame -> Activity XML plus `BaseActivity<Binding>`.
- Modal design -> existing base dialog or bottom sheet class.
- Repeated list item -> `item_feature.xml` plus `ListAdapter` and `DiffUtil.ItemCallback`.

### Layout

- Prefer `ConstraintLayout` for complex screens.
- Keep layout hierarchy shallow.
- Use constraints, guidelines, barriers, and chains instead of deeply nested `LinearLayout`.
- Use `0dp` match constraints inside `ConstraintLayout` when a child fills constrained space.
- Use `wrap_content` for content-sized views.
- Avoid absolute pixel positioning.
- Avoid fixed heights for text containers unless the design requires clipping.
- Support different text lengths and localization.

### Spacing

- Convert Figma spacing values to `dp`.
- Move repeated spacing into `dimens.xml`.
- Preserve visual rhythm, but allow Android responsive behavior.
- Prefer start/end over left/right.
- Respect system bars, keyboard, display cutout, and gesture areas through the existing base inset hooks.

### Typography

- Convert repeated text styles into Android styles.
- Put user-facing text in `strings.xml`.
- Use `sp` for text size.
- Keep text line count and ellipsize behavior explicit when truncation is intended.
- Do not hard-code text from Figma directly in layout files.

### Colors

- Put reusable colors in `colors.xml`.
- Prefer semantic names such as `color_primary`, `color_text_primary`, `color_surface`, `color_error`.
- Do not duplicate raw hex values across layouts.
- Check contrast for important text and controls.

### Drawables And Shapes

- Use XML drawables for simple backgrounds, strokes, corners, selectors, and gradients.
- Use vector drawables for simple icons.
- Export raster assets only when vector/XML cannot represent the design correctly.
- Name assets with Android resource names: lowercase and underscores.

### Images And Icons

- Export icons as vector assets when possible.
- Export photos or complex illustrations as WebP or PNG based on transparency and quality needs.
- Provide density-aware assets when using raster images.
- Add `contentDescription` for meaningful images.
- Mark decorative images as not important for accessibility when needed.

### Components

- Repeated Figma components should become one of:
  - Android style.
  - Reusable layout include.
  - Custom view only when style/include is not enough.
  - Adapter item layout for list rows.

Do not create a custom view just to avoid writing normal XML.

## XML Implementation Checklist

For every Figma-to-XML screen:

- Create or update XML layout under `app/src/main/res/layout`.
- Use ViewBinding generated from that XML.
- Extend the existing base Fragment, Activity, dialog, or bottom sheet.
- Put strings in `strings.xml`.
- Put repeated dimensions in `dimens.xml`.
- Put repeated colors in `colors.xml`.
- Put simple shape backgrounds in `drawable`.
- Use `ListAdapter` and `DiffUtil` for dynamic lists.
- Keep click and state logic in Fragment/ViewModel according to MVVM.
- Verify layout with realistic long text and small-screen assumptions.

## Responsive Behavior

Figma frames are usually static snapshots. Android screens must be responsive.

When implementing:

- Prefer constraints over fixed coordinates.
- Use scroll containers when content can exceed the viewport.
- Use `layout-w600dp` or `layout-w840dp` only when the user asks for tablet/adaptive layouts or the design provides them.
- Keep important actions reachable when the keyboard is open.
- Avoid overlapping content when system font size increases.

## Agent Handoff

When finishing a Figma-to-XML task, report:

- Figma frame or component implemented.
- Android XML/layout files changed.
- Resource files changed.
- Kotlin files changed.
- States covered.
- States assumed because the design did not specify them.
- Verification performed.
