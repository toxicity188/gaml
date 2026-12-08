# #0009 Enum constants with class bodies selected a reflective adapter for their anonymous subclass.

- 2026-12-08T09:11:59Z `issue`: Enum constants with class bodies selected a reflective adapter for their anonymous subclass.
- 2026-12-08T09:12:22Z `attempt`: Delegated enum constant subclass lookup to its declaring enum adapter. (worked)
- 2026-12-08T09:12:22Z `fix`: BindingTest.enumConstantBodyUsesItsDeclaredName passes for inferred and Object-declared writes.
