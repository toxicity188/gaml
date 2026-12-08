# #0010 Ordinary Java getter annotations did not participate in property names or aliases.

- 2026-12-08T09:14:34Z `issue`: Ordinary Java getter annotations did not participate in property names or aliases.
- 2026-12-08T09:15:03Z `attempt`: Merged annotated ordinary accessor metadata into per-type property and constructor plans. (worked)
- 2026-12-08T09:15:03Z `fix`: BindingTest.ordinaryAccessorContributesSerializedNameAndAliases passes with record, constructor and priority tests.
