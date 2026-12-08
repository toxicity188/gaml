# #0008 A factory catching nested lookup failure could publish dependent adapters tied to abandoned placeholders.

- 2026-12-08T09:10:28Z `issue`: A factory catching nested lookup failure could publish dependent adapters tied to abandoned placeholders.
- 2026-12-08T09:10:48Z `attempt`: Tracked pending resolution in insertion order and discarded the failed lookup and its nested entries. (worked)
- 2026-12-08T09:10:49Z `fix`: ContractTest.caughtNestedLookupFailureDiscardsItsDependentAdapters passes.
