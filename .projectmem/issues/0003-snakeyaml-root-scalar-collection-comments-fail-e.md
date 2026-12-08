# #0003 SnakeYAML root scalar/collection comments fail emission or get overwritten on single-document composition.

- 2026-12-08T08:54:13Z `issue`: SnakeYAML root scalar/collection comments fail emission or get overwritten on single-document composition. [TreeTest.java:39]
- 2026-12-08T08:55:29Z `attempt`: Used composition iterator for leading comments and root-node emission separate from document comments; iterator dropped trailing inline comments. (partial)
- 2026-12-08T08:55:29Z `attempt`: Captured trailing root inline comment from event preflight and emitted it at document boundary. (worked)
- 2026-12-08T08:55:29Z `fix`: TreeTest.rootCommentsAndSeparatedDocumentHeaderSurvive passes for scalar, flow sequence, block mapping and comment-only input.
