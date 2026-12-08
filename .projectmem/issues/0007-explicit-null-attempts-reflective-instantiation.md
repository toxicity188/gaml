# #0007 Explicit null attempts reflective instantiation planning for interface-typed record properties.

- 2026-12-08T09:09:21Z `issue`: Explicit null attempts reflective instantiation planning for interface-typed record properties.
- 2026-12-08T09:09:49Z `attempt`: Used the registered adapter chain for nulls and bypassed reflective planning at the built-in fallback. (worked)
- 2026-12-08T09:09:49Z `fix`: Interface null read/write and rejection of a concrete mapping pass together with directional adapter tests.
