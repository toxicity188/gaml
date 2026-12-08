# #0006 A serializer-only registration suppressed delegated deserializer's explicit null opt-in.

- 2026-12-08T09:05:20Z `issue`: A serializer-only registration suppressed delegated deserializer's explicit null opt-in.
- 2026-12-08T09:05:43Z `attempt`: Resolved null dispatch separately for each adapter direction. (worked)
- 2026-12-08T09:05:43Z `fix`: ContractTest.oneDirectionRegistrationPreservesDelegatedNullHandling passes.
