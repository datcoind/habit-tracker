# App artwork after feature completion

This base has generic launcher/onboarding placeholders. Final artwork depends on the actual app name, completed features and theme; do not invent product features for the base.

## Agent trigger

When the user asks to finish an app, prepare release assets, or says “Tạo bộ ảnh app theo docs/APP_ARTWORK.md”, inspect the completed features and current screens, then create the artwork set below. Do not treat vector icons or temporary placeholders as finished artwork. Ask only for missing brand facts that cannot be inferred from the app.

Suggested user request:

> App đã hoàn thiện tính năng. Hãy tạo bộ ảnh theo docs/APP_ARTWORK.md, dùng đúng giao diện và tính năng hiện tại, tích hợp icon và ba ảnh onboarding vào app, xuất thêm feature graphic.

## Deliverables

| Asset | Output | Requirements |
| --- | --- | --- |
| App icon | `artwork/app_icon_512.png`, exactly 512×512 | Raster PNG, simple recognizable mark, aligned with the actual app theme; no baked rounded outer mask |
| Onboarding 1–3 | `artwork/onboarding_1.png` through `onboarding_3.png` | Three separate portrait raster images; agree on the app's portrait canvas (default 1080×1920); consistent ratio and palette |
| Feature graphic | `artwork/feature_graphic_1024x500.png`, exactly 1024×500 | Landscape raster; app name and real feature highlights, readable at reduced size |

Each exported onboarding composition places a short feature title/description at the top and a real screenshot or an accurate feature illustration below. Use three distinct features that work in the app. Never show fabricated buttons, screens, results or unsupported claims. For runtime onboarding, keep visible titles/descriptions in localized XML strings and use the corresponding feature image below; avoid duplicate baked and XML captions.

## Workflow

1. Read the real feature screens, branding, resources and supported functionality. Capture representative screens with an attached device/emulator if available. Otherwise use clearly identified feature illustrations; never label a fabricated UI as a screenshot.
2. Use the available image-generation tool for raster icon/feature illustrations and reference the actual screenshots when using them. Keep a consistent style across the set. Do not replace requested image assets with SVG/XML illustrations.
3. Inspect every generated image at full size and thumbnail size. Verify exact pixel dimensions, text spelling, cropping, contrast and consistency. Keep important content away from image edges.
4. Export optimized runtime images under `drawable-nodpi/` (PNG/WebP as appropriate), wire three onboarding images in their Fragments, and replace generic titles/descriptions in `strings.xml`. Use density-appropriate launcher/adaptive icon foreground assets and preserve adaptive safe areas. A store icon is not a complete adaptive launcher resource by itself.
5. Retain full-resolution artwork under `artwork/`. Document screenshot/illustration provenance and the chosen features in `artwork/README.md` when creating the set.
6. Verify the launcher, all onboarding pages, font scaling, small-screen layouts and screenshots. Run resource/build verification; report any unavailable device checks. Deliver the four groups of files and list the resources updated.

Only generate this set once the actual app features/branding are known. Current base placeholders are intentionally not final store artwork.
