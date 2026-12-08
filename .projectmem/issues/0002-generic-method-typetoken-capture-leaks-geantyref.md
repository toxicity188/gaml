# #0002 Generic-method TypeToken capture leaks GeAnTyRef UnresolvedTypeVariableException.

- 2026-12-08T08:52:27Z `issue`: Generic-method TypeToken capture leaks GeAnTyRef UnresolvedTypeVariableException. [reflect/TypeToken.java]
- 2026-12-08T08:52:46Z `attempt`: Named upstream exception in catch clause; upstream class is package-private and compilation rejected it. (failed)
- 2026-12-08T08:53:12Z `attempt`: Wrapped failures from exact captured-supertype lookup in IllegalArgumentException, preserving cause. (worked)
- 2026-12-08T08:53:12Z `fix`: ContractTest.validationAndFailedResolutionCleanup passes on JDK 17.
