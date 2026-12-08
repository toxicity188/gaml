# #0014 Default reflective writes omit null constructor properties that are required on read. Binding diagnostics also join keys and indices with ambiguous dots.

- 2026-12-08T10:48:58Z `issue`: Default reflective writes omit null constructor properties that are required on read. Binding diagnostics also join keys and indices with ambiguous dots.
- 2026-12-08T10:59:10Z `attempt`: Retain required null constructor properties and format typed binding path segments. API regression tests pass, including legacy registration and custom adapter paths. (worked)
- 2026-12-08T11:00:02Z `fix`: Required reference constructor properties now retain null on writes. Binding diagnostics distinguish mapping keys and sequence indices, including literal empty keys. The full test/check/build/javadoc run passed all 40 tests.
