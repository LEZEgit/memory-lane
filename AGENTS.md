# Memory Lane development

- Use PRODUCT.md, the requested numbered file in specs/, and the applicable ACCEPTANCE.md scenarios as the requirements. Check prerequisites in specs/README.md before starting. Ask the maintainer to resolve conflicting requirements or approve a proposed scope change before implementing it.
- Start each implementation from the accepted main branch on feat/NNN-short-name. Keep fixes for the same spec on that branch through review. Keep changes scoped to the spec and its necessary integration points.
- Build the debug APK and run the spec's acceptance scenario. Record the device, actions, expected and observed behavior, and anything still unverified. Supply the APK path and a short manual test for the maintainer.
- Use the maintainer's configured Git author. For commits with Codex contributions, append the Git trailer `Co-authored-by: Codex <codex@assistant.invalid>` after a blank line. This is a descriptive local attribution.
- Push the verified feature branch for review. Include the spec, verification results, and manual test in the pull request. The maintainer tests and approves the feature before merge into main. Keep follow-up changes on the same branch until acceptance.
