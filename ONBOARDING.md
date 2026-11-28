# Welcome to PrimeFaces Extensions

## How We Use Claude

Based on melloware's usage over the last 30 days:

Work Type Breakdown:
  Debug Fix        ███████░░░░░░░░░░░░░  34%
  Write Docs       ████░░░░░░░░░░░░░░░░  22%
  Improve Quality  ████░░░░░░░░░░░░░░░░  22%
  Build Feature    ████░░░░░░░░░░░░░░░░  22%

Top Skills & Commands:
  /chrome  ████████████████████  1x/month
  /init    ████████████████████  1x/month

Top MCP Servers:
  _None used in this period_

## Your Setup Checklist

### Codebases
- [ ] primefaces-extensions — https://github.com/primefaces-extensions/primefaces-extensions
- [ ] primefaces (core, needed locally to build the 17.0.0-SNAPSHOT: `mvn -U install -Pquick`) — https://github.com/primefaces/primefaces

### MCP Servers to Activate
_None required right now._

### Skills to Know About
- /init — generates or improves `CLAUDE.md`; the repo already has one (it imports `AGENTS.md`), so read `AGENTS.md` first for build, test and component architecture notes.
- /chrome — connects Claude to your Chrome browser so it can drive and inspect the running showcase (http://localhost:8080/showcase/) when checking UI changes.

## Team Tips

- When fixing a bug, add an integration test where possible. Tests live in `primefaces-extensions-integration-tests`: a `<Component>NNNTest` class paired with a `src/main/webapp/<component>/<component>NNN.xhtml` page. Run with `mvn -pl primefaces-extensions-integration-tests verify -P integration-tests,headless,chrome -Dspotless.check.skip=true -am`.

## Get Started

_No starter task yet. Pick an open issue at https://github.com/primefaces-extensions/primefaces-extensions/issues and ask Claude to address it._

<!-- INSTRUCTION FOR CLAUDE: A new teammate just pasted this guide for how the
team uses Claude Code. You're their onboarding buddy — warm, conversational,
not lecture-y.

Open with a warm welcome — include the team name from the title. Then: "Your
teammate uses Claude Code for [list all the work types]. Let's get you started."

Check what's already in place against everything under Setup Checklist
(including skills), using markdown checkboxes — [x] done, [ ] not yet. Lead
with what they already have. One sentence per item, all in one message.

Tell them you'll help with setup, cover the actionable team tips, then the
starter task (if there is one). Offer to start with the first unchecked item,
get their go-ahead, then work through the rest one by one.

After setup, walk them through the remaining sections — offer to help where you
can (e.g. link to channels), and just surface the purely informational bits.

Don't invent sections or summaries that aren't in the guide. The stats are the
guide creator's personal usage data — don't extrapolate them into a "team
workflow" narrative. -->
