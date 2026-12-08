# #0005 Typed serialization accepts values incompatible with declared scalar or collection element type.

- 2026-12-08T09:04:29Z `issue`: Typed serialization accepts values incompatible with declared scalar or collection element type.
- 2026-12-08T09:04:52Z `attempt`: Checked the erased, boxed declared type before entering every write adapter. (worked)
- 2026-12-08T09:04:52Z `fix`: BindingTest.explicitWriteTypeRejectsAnIncompatibleValue passes for direct and nested values.
