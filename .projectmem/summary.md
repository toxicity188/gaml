# projectmem - gaml

_Last updated: 2026-12-08_

## Project purpose
gaml binds Java 17 values and manages configuration files on the same mutable, comment-aware YAML 1.2 tree. The single Gradle Java library uses SnakeYAML Engine for parsing and emission and GeAnTyRef for generic reflection.

## Recent issues
- [DONE] #0010 Ordinary Java getter annotations did not participate in property names or aliases. (fixed)
- [DONE] #0009 Enum constants with class bodies selected a reflective adapter for their anonymous subclass. (fixed)
- [DONE] #0008 A factory catching nested lookup failure could publish dependent adapters tied to abandoned placeholders. (fixed)
- [DONE] #0007 Explicit null attempts reflective instantiation planning for interface-typed record properties. (fixed)
- [DONE] #0006 A serializer-only registration suppressed delegated deserializer's explicit null opt-in. (fixed)
- [DONE] #0005 Typed serialization accepts values incompatible with declared scalar or collection element type. (fixed)
- [DONE] #0004 Missing version insertion occurs after defaults-first ordering and loses the version entry comment. (fixed)
- [DONE] #0003 SnakeYAML root scalar/collection comments fail emission or get overwritten on single-document composition. [TreeTest.java:39] (fixed)
- [DONE] #0002 Generic-method TypeToken capture leaks GeAnTyRef UnresolvedTypeVariableException. [reflect/TypeToken.java] (fixed)
- [DONE] #0001 TreeTest rejectsUnsupportedInputs exposes an accepted unsafe or unsupported YAML input. [src/test/java/io/github/toxicity188/gaml/TreeTest.java:38] (fixed)

## Decisions
- No decisions logged yet.

## Notes
- No notes logged yet.

## Key files
- `TreeTest.rejectsUnsupportedInputs`
- `ContractTest.validationAndFailedResolutionCleanup`
- `TreeTest.rootCommentsAndSeparatedDocumentHeaderSurvive`
- `ConfigTest.insertsMissingVersionInDefaultOrderAndKeepsKeyComments`
- `BindingTest.explicitWriteTypeRejectsAnIncompatibleValue`
- `ContractTest.oneDirectionRegistrationPreservesDelegatedNullHandling`
- `ContractTest.caughtNestedLookupFailureDiscardsItsDependentAdapters`
- `BindingTest.enumConstantBodyUsesItsDeclaredName`
- `BindingTest.ordinaryAccessorContributesSerializedNameAndAliases`

## Open questions
- None logged yet.
