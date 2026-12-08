# #0001 TreeTest rejectsUnsupportedInputs exposes an accepted unsafe or unsupported YAML input.

- 2026-12-08T08:42:12Z `issue`: TreeTest rejectsUnsupportedInputs exposes an accepted unsafe or unsupported YAML input. [src/test/java/io/github/toxicity188/gaml/TreeTest.java:38]
- 2026-12-08T08:43:27Z `attempt`: Disabled implicit Engine merge resolution and rejected explicit merge tags before composition. (worked)
- 2026-12-08T08:43:27Z `fix`: TreeTest.rejectsUnsupportedInputs passes with merge key rejection.
