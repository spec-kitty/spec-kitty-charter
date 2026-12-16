// @ts-check
import { defineConfig } from 'astro/config';
import starlightOpenAPI from 'starlight-openapi';
import { defineDocKittyIntegrations } from '@open-kitty/doc-toolkit/config';
import { specKittyTheme } from '@open-kitty/doc-toolkit/themes/spec-kitty/index.ts';

// The docs tree lives at the repository root (../docs); this site/ project only
// renders it. GitHub Pages serves a project site under /<repo>, so BASE is that
// path. SITE and BASE can be overridden for a local preview at the domain root.
const SITE = process.env.DK_SITE ?? 'https://spec-kitty.github.io';
const BASE = process.env.DK_BASE ?? '/spec-kitty-charter';

export default defineConfig({
  site: SITE,
  base: BASE,
  // The DDD patterns reference moved out of the generator-owned glossary tree to
  // docs/development/ (issue #200): its hub is now authored, so the generated
  // glossary hub no longer needs a hand-added line it would drop on rebuild.
  // Keep the old URL alive. The source route is base-free (dist has no base/ dir),
  // but the target must carry BASE so the emitted stub redirects to a live in-base
  // URL in the browser (doc-kitty #61: a base-less redirect target resolves outside
  // the site base and fails check:built-links).
  redirects: {
    '/glossary/ddd-patterns': `${BASE}/development/ddd-patterns`,
  },
  integrations: defineDocKittyIntegrations({
    title: 'spec-kitty-charter',
    description: 'The Spec Kitty charter: a Java service and its OpenAPI contract, the Brain Kitty governance producer.',
    // MUST equal the site `base` above.
    base: BASE,
    // MUST equal the loader `base` in src/content.config.ts. Without it the toolkit
    // looks for site/docs, ignores docs/_meta/sections.yaml and lists drafts in the sitemap.
    docsDir: '../docs',
    // Add a source link to each authored page. siteDir is the repo-relative Astro
    // project folder; the loader's page paths lead from it to ../docs.
    repository: { provider: 'github', repo: 'spec-kitty/spec-kitty-charter', branch: 'main', siteDir: 'site' },
    // Brain Kitty brand mark (olive bow tie) over the Spec Kitty theme.
    theme: { extends: specKittyTheme, assets: { logo: './src/assets/brain-kitty.png' } },
    markua: true,
    // Diagrams render at build time (since DocKitty 0.7.0, DK_DIAGRAM_BUILD_RENDER=build in CI): Mermaid
    // through Playwright's Chromium, PlantUML through the render service (DK_PLANTUML_SERVER_URL).
    diagrams: true,
    // Render ```gherkin fences as structured scenarios and warn on imperative steps
    // (silence a step with @dk:allow=imperative). Fences only: no generated feature
    // pages — the contracts/charter/scenarios/*.feature pipeline is a separate choice.
    gherkin: { fences: true, lint: { imperativeSteps: true } },
    // Link each generated group's title to its index page (since 0.7.0); groups
    // and metadata blocks keep their default collapsed behaviour. The default child cap
    // (0.8.0, 50 pages) folds the changelog and ADR hubs into one "N pages" entry each:
    // their hub pages list every entry, so the sidebar need not repeat them on every page.
    sidebar: { titleIsIndex: true },
    // Print layer (0.8.0): a printed page drops the screen chrome and prints light in dark mode.
    print: true,
    // Starlight escape hatch: show a clickable anchor on every heading (since 0.4.0).
    starlight: { markdown: { headingLinks: true } },
    // The charter contract as API reference pages at <base>/reference/api/main/, with the raw file and its
    // .sha256 beside it. The bundle is staged by scripts/stage-docs-inputs.mjs. It is unreleased (0.x).
    openapi: {
      renderer: starlightOpenAPI,
      section: 'reference/api',
      specs: [{ path: 'openapi/charter-openapi.yaml', label: 'main', released: false }],
      // List each operation below its contract version in llms.txt (since 0.7.0).
      llmsOperations: true,
    },
    // MUST match the loader in src/content.config.ts.
    indexBasename: ['README'],
  }),
});
