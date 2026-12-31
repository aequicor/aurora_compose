---
name: compose-design-review
description: Review Compose UI against Material, Wear and Android design guidelines and accessibility (ATF) checks, for local @Previews, hosted catalog renders or UI Builder designs. Use when asked to review, audit or critique a screen or component's design, accessibility, contrast, touch targets or font scaling.
metadata:
  aurora-ui: "true"
  title-ru: "Проверка дизайна Compose"
  title-en: "Compose design review"
  description-ru: "Проверка дизайна и доступности интерфейсов Compose."
  description-en: "Review Compose design and accessibility."
  title-es: "Revisión de diseño de Compose"
  description-es: "Revisar diseño y accesibilidad en Compose."
  title-fr: "Revue de conception Compose"
  description-fr: "Vérifier le design et l’accessibilité Compose."
  title-de: "Compose-Designprüfung"
  description-de: "Design und Barrierefreiheit in Compose prüfen."
  title-pt: "Revisão de design do Compose"
  description-pt: "Verificar design e acessibilidade no Compose."
  keywords-ru: "Compose Android UI"
  keywords-en: "Compose Android UI"
  keywords-es: "Compose Android UI"
  keywords-fr: "Compose Android UI"
  keywords-de: "Compose Android UI"
  keywords-pt: "Compose Android UI"
---

Project integration: follow AGENTS.md and Aurora project skills first. Read related skills and references from this repository under skills/; do not install or use user-profile copies. If an external tool is unavailable, report the limitation and use available project checks.


# Compose design review

Judges rendered Compose UI against the catalog's published design guidelines and against
accessibility checks. It reviews renders; producing them is the `compose-preview` skill's job
(local previews) or the hosted catalog's (`compose-catalog`). A request to just show a component
does not need a review.

## The rules

- **Rules come from the catalog.** They live in the catalog's `ui-builder.guidelines.json`. Never
  invent rules or copy a list of Material or Wear rules into a reply. A project with no guidelines
  of its own is reviewed against the shared rule packs chosen by what each preview draws (widgets
  need the widget packs and a `@LauncherWidgetPreview`), not against a component catalog.
- **Pick the lane before calling tools.** A UI Builder design, local `@Preview`s, a hosted catalog
  preview and a CLI-only project each have their own tools; the table in
  [design-guidelines.md § Choose the review lane](./references/design-guidelines.md#choose-the-review-lane)
  says which. A catalog name is not a request to clone it.
- **Evidence or nothing.** A visual comparison needs pixels: inspect the required frames. Never
  claim visual coverage from hashes, and say which rules went unchecked.
- **Accessibility has two halves.** Look at the render yourself, then run ATF (`details: ["a11y"]`
  on a render, `compose-render check a11y` (`a11y` before 2.106.0), or `catalog_get_preview_data kind=a11y/atf`). A new ATF
  error blocks; see [a11y.md](./references/a11y.md).

**Hand multi-render reviews to `design-reviewer`.** If a `design-reviewer` subagent is available
(the compose-agent-plugins plugins ship one), delegate accessibility, font-scale, round-device and
other matrix checks to it so the images stay out of your context, and relay its verdict and paths.
Give it the subject, home or revision, catalog rules and requested coverage. Without one, run the
same checklist yourself and say that delegation was unavailable. Prefer only the relevant
individual images or a bounded comparison sheet.

Finish with the compact review and the offer of another run in
[design-guidelines.md § Show the review](./references/design-guidelines.md#show-the-review-and-offer-another-run).

## Reference index

| Topic | Read |
| --- | --- |
| The review checklist: lanes, UI Builder keyless review, local previews and surfaces, the `compose-render review` CLI loop, provider runs and keys, hosted results, evidence, presenting the review | [design-guidelines.md](./references/design-guidelines.md) |
| Accessibility: visual review, ATF checks, `compose-render check a11y`, `--fail-on` | [a11y.md](./references/a11y.md) |

To review a pull request's UI changes (base against head), use the `compose-preview-review` skill.
