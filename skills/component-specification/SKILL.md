---
name: component-specification
description: Write or revise a user-facing specification for an Aurora UI Kit component, including usage scenarios, Compose examples, and its public API.
metadata:
  aurora-ui: "true"
  title-ru: "Спецификация компонента"
  title-en: "Component specification"
  title-es: "Especificación de componentes"
  title-fr: "Spécification de composant"
  title-de: "Komponentenspezifikation"
  title-pt: "Especificação de componentes"
  description-ru: "Описывает сценарии, поведение и публичный API компонента Aurora."
  description-en: "Document Aurora component scenarios, behavior, and public API."
  description-es: "Documenta los escenarios, el comportamiento y la API pública de un componente Aurora."
  description-fr: "Documente les scénarios, le comportement et l’API publique d’un composant Aurora."
  description-de: "Dokumentiert Szenarien, Verhalten und öffentliche API einer Aurora-Komponente."
  description-pt: "Documenta cenários, comportamento e API pública de um componente Aurora."
  keywords-ru: "документация контракт сценарии API"
  keywords-en: "documentation contract scenarios API"
  keywords-es: "documentación contrato escenarios API"
  keywords-fr: "documentation contrat scénarios API"
  keywords-de: "Dokumentation Vertrag Szenarien API"
  keywords-pt: "documentação contrato cenários API"
---

# Component specification

Resolve the component in the Aurora catalog. For an existing component, reconcile its public declarations in `commonMain`, implementation, gallery examples in `docs/`, and relevant tests. For a planned component, distinguish proposals and open decisions. Deliver a standalone article in the user's language and requested format (Markdown by default). Update the gallery when it is the requested destination.

## Usage scenarios

Open with the purpose, when to use the component, its import, and the smallest working Compose example. Order the remaining scenarios from common to specialized. For each, explain when it matters, show a short Kotlin example, and give the setup, action, and expected observation. A variation can show just the changed lines if it names the base example, insertion point, and any extra imports.

Derive coverage from caller choices and reachable interaction paths. Trace input handlers, including delegated platform handling, through state changes and callbacks. Compare the affected level, resulting selection, focus target and visible focus indication where applicable. Account for alternatives that suppress an action, redirect navigation or activate a layout fallback. Describe the conditions that reach each distinct outcome. Distinguish a focus request from observed focus on a tested platform.

When an option, input method, theme setting or Motion preference changes the result, demonstrate the difference within the relevant scenario. A shared example can support several paths: give the exact edit or action for each and what the reader will observe. Place a resolvable source link and the declaration or handler name beside the claim. Where a test exercises that path, link and name the test, identify its assertion and platform, and qualify any outcome beyond that evidence.

## Public API reference

End with a separate parameter table for each public callable by component part and overload, identified by signature and linked declaration. Give each parameter's purpose, Kotlin type, required status and exact declared default expression, preserving named constants, theme references and lambdas. Include public enum values. Explain who owns state and when callbacks run relative to the transition.

## Check from source to article

- Walk the public declarations and match each overload and parameter to its own table and row. Compare default expressions with the declaration verbatim.
- Walk the requested scenarios and the distinct caller-visible branches found in handlers and tests. Locate the code, reproducible observation and named evidence for each in the article. Fill gaps even when the parameter already appears in the reference.
- Reconstruct each snippet using only the article and check it against the public API. Identify examples or behaviors checked only by inspection; report an execution result only for the example, test and platform actually run.
