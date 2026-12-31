# Contributing

## Report a problem

Include the mod version, Minecraft version, Fabric Loader and API versions, operating system, Java version and steps from a fresh world. Describe the expected result and what happened instead. Include GUI scale and F8 distance for camera issues. Remove local paths, user names and tokens from logs.

## Make a change

1. Create a branch from the current default branch. Keep one behavior change per branch.
2. Keep simulation logic independent of client rendering. Document units, state ownership, side effects and unusual choices in JavaDoc or focused inline comments.
3. Add a regression test that reproduces the issue. Check camera or rendering changes in a disposable client world.
4. Run the [build and tests](docs/development.md). Report which manual checks ran and what remains unverified.
5. Update the relevant guide, changelog and roadmap. Review staged files before committing.

Keep saves, personal settings, generated outputs and credentials out of changes. Keep the Gradle Wrapper JAR tracked.

## Licensing contributions

Submit only work you have permission to contribute under the
[MIT License](LICENSE). Preserve existing
copyright notices and identify the source and license of any third party
material. Do not include Minecraft files in a contribution.
